package com.cyberheist.duel;

import com.cyberheist.duel.dto.MatchmakingStatusResponse;
import com.cyberheist.exception.ConflictException;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleType;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Random-opponent matchmaking (Phase 14): one queue row per searching
 * player, matched first-come to an identical-terms waiter.
 *
 * <p>Entering the queue is consent to play whoever matches — a matched duel
 * starts ACTIVE with the earlier waiter as challenger, no extra accept
 * step. Matching runs inside the caller's transaction under row locks (own
 * row first, then the chosen candidate's), so two simultaneous searches
 * cannot claim the same waiter twice; the loser of that race simply keeps
 * waiting and matches on a later poll.
 *
 * <p>Waits expire lazily after {@value #WAITING_TTL_SECONDS}s: a stale
 * entry is deleted by the next enter/poll that touches it and reported as
 * {@code TIMEOUT} once. There is no sweeper job, matching the lazy-expiry
 * design used for energy and boss cooldowns.
 */
@Service
public class MatchmakingService {

    private static final Logger log = LoggerFactory.getLogger(MatchmakingService.class);

    static final Duration WAITING_TTL = Duration.ofSeconds(120);

    private final MatchmakingQueueRepository queue;
    private final DuelRepository duels;
    private final DuelService duelService;
    private final Clock clock;

    @Autowired
    public MatchmakingService(MatchmakingQueueRepository queue, DuelRepository duels, DuelService duelService) {
        this(queue, duels, duelService, Clock.systemUTC());
    }

    MatchmakingService(MatchmakingQueueRepository queue, DuelRepository duels, DuelService duelService, Clock clock) {
        this.queue = queue;
        this.duels = duels;
        this.duelService = duelService;
        this.clock = clock;
    }

    /**
     * Enters (or re-enters) the queue on these terms and tries to match.
     * Re-entering with different terms replaces the search; re-entering
     * while already matched reports that duel instead.
     */
    @Transactional
    public MatchmakingStatusResponse enter(UUID userId, PuzzleType type, MissionDifficulty difficulty) {
        Instant now = clock.instant();
        var existing = queue.findByUserIdForUpdate(userId);
        if (existing.isPresent()) {
            MatchmakingEntry entry = existing.get();
            if (entry.getStatus() == MatchmakingStatus.MATCHED) {
                MatchmakingStatusResponse matched = matchedResponseIfLive(entry);
                if (matched != null) {
                    return matched;
                }
                queue.delete(entry);
            } else if (isStale(entry, now) || !entry.hasTerms(type, difficulty)) {
                // Stale or changed terms: the fairness clock restarts with a fresh row.
                queue.delete(entry);
            } else {
                return tryMatch(entry, now);
            }
        }
        MatchmakingEntry entry = queue.save(new MatchmakingEntry(UUID.randomUUID(), userId, type, difficulty));
        return tryMatch(entry, now);
    }

    /** Polls the caller's queue state, expiring stale waits and retrying the match. */
    @Transactional
    public MatchmakingStatusResponse poll(UUID userId) {
        Instant now = clock.instant();
        var found = queue.findByUserIdForUpdate(userId);
        if (found.isEmpty()) {
            return idle();
        }
        MatchmakingEntry entry = found.get();
        if (entry.getStatus() == MatchmakingStatus.MATCHED) {
            MatchmakingStatusResponse matched = matchedResponseIfLive(entry);
            if (matched != null) {
                return matched;
            }
            queue.delete(entry);
            return idle();
        }
        if (isStale(entry, now)) {
            queue.delete(entry);
            return new MatchmakingStatusResponse("TIMEOUT", null,
                    entry.getPuzzleType().name(), entry.getDifficulty().name(), entry.getCreatedAt());
        }
        return tryMatch(entry, now);
    }

    /** Leaves the queue. A matched player cannot abandon the duel this way. */
    @Transactional
    public MatchmakingStatusResponse cancel(UUID userId) {
        var found = queue.findByUserIdForUpdate(userId);
        if (found.isEmpty()) {
            return idle();
        }
        MatchmakingEntry entry = found.get();
        if (entry.getStatus() == MatchmakingStatus.MATCHED
                && matchedResponseIfLive(entry) != null) {
            throw new ConflictException("You already have a matched duel — play it or let it expire");
        }
        queue.delete(entry);
        return idle();
    }

    // ------------------------------------------------------------------ internals

    private MatchmakingStatusResponse tryMatch(MatchmakingEntry entry, Instant now) {
        Instant cutoff = now.minus(WAITING_TTL);
        List<MatchmakingEntry> candidates = queue.findWaitingCandidates(
                entry.getUserId(), entry.getPuzzleType(), entry.getDifficulty(), cutoff,
                PageRequest.of(0, 1));
        if (candidates.isEmpty()) {
            return waiting(entry);
        }
        MatchmakingEntry candidate = candidates.get(0);
        if (candidate.getStatus() != MatchmakingStatus.WAITING) {
            // Claimed by a concurrent search while we waited for the lock.
            return waiting(entry);
        }
        if (duels.countOpenBetween(entry.getUserId(), candidate.getUserId()) > 0) {
            return waiting(entry);
        }

        Duel duel = duelService.createFromMatchmaking(
                candidate.getUserId(), entry.getUserId(), entry.getPuzzleType(), entry.getDifficulty());
        candidate.markMatched(duel.getId());
        queue.save(candidate);
        entry.markMatched(duel.getId());
        queue.save(entry);
        log.info("Matchmaking paired {} with {} in duel {} ({} {})", candidate.getUserId(),
                entry.getUserId(), duel.getId(), entry.getPuzzleType(), entry.getDifficulty());
        return matched(entry, duel.getId());
    }

    /** The MATCHED response if the duel is still live; null when it has ended (entry is expendable). */
    private MatchmakingStatusResponse matchedResponseIfLive(MatchmakingEntry entry) {
        if (entry.getDuelId() == null) {
            return null;
        }
        return duels.findById(entry.getDuelId())
                .filter(duel -> duel.getStatus() == DuelStatus.ACTIVE || duel.getStatus() == DuelStatus.PENDING)
                .map(duel -> matched(entry, duel.getId()))
                .orElse(null);
    }

    private boolean isStale(MatchmakingEntry entry, Instant now) {
        return entry.getCreatedAt() != null && !entry.getCreatedAt().isAfter(now.minus(WAITING_TTL));
    }

    private static MatchmakingStatusResponse idle() {
        return new MatchmakingStatusResponse("IDLE", null, null, null, null);
    }

    private static MatchmakingStatusResponse waiting(MatchmakingEntry entry) {
        return new MatchmakingStatusResponse("WAITING", null,
                entry.getPuzzleType().name(), entry.getDifficulty().name(), entry.getCreatedAt());
    }

    private static MatchmakingStatusResponse matched(MatchmakingEntry entry, UUID duelId) {
        return new MatchmakingStatusResponse("MATCHED", duelId,
                entry.getPuzzleType().name(), entry.getDifficulty().name(), entry.getCreatedAt());
    }
}
