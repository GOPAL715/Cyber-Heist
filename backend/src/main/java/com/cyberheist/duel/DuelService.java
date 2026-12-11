package com.cyberheist.duel;

import com.cyberheist.activity.ActivityService;
import com.cyberheist.activity.ActivityType;
import com.cyberheist.duel.dto.DuelPlayResponse;
import com.cyberheist.duel.dto.HeadToHeadResponse;
import com.cyberheist.duel.dto.DuelResponse;
import com.cyberheist.duel.dto.DuelSocketMessage;
import com.cyberheist.duel.dto.DuelSubmitResponse;
import com.cyberheist.duel.ws.DuelSocketRegistry;
import com.cyberheist.exception.ConflictException;
import com.cyberheist.friend.FriendRequestRepository;
import com.cyberheist.game.BusinessCalendar;
import com.cyberheist.game.MilestoneRewardService;
import com.cyberheist.game.PlayerMilestoneService;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.player.PlayerProfileRepository;
import com.cyberheist.puzzle.GeneratedPuzzle;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleService;
import com.cyberheist.puzzle.PuzzleType;
import com.cyberheist.reward.Reward;
import com.cyberheist.user.User;
import com.cyberheist.user.UserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

/**
 * Async puzzle duels between friends (Phase 12).
 *
 * <h2>How a duel runs</h2>
 * The challenger picks type and difficulty and sends the challenge; the
 * opponent accepts (or declines). From activation, each side starts their
 * own puzzle whenever they are ready — same type and difficulty, own seed,
 * own window from the provider, no mission-speed modifier (like boss
 * stages, the window is the race's terms, set by the catalogue entry the
 * challenger picked). The first correct answer does not end it: the second
 * side still plays, and the faster elapsed time wins. A wrong answer or an
 * expired window loses on the spot. A duel unresolved 24 hours after
 * activation expires: a lone solver wins by forfeit, otherwise it is a
 * draw with no winner.
 *
 * <h2>Trust and locking</h2>
 * Submissions carry only a puzzle id and an answer, validated by
 * re-deriving the challenge from the stored seed — the same trust model as
 * missions and bosses, and attempts live in the same table with the same
 * one-submission rule. Every transition locks the duel row first (then,
 * only when paying a winner, the winner's profile), serialising concurrent
 * submissions, expiries and payouts so a win is paid exactly once. Nothing
 * runs on a timer: expiry is resolved lazily on access, anchored to the
 * instants that actually passed, like boss cooldowns.
 *
 * <h2>Rewards</h2>
 * The winner receives a fixed catalogue reward through the ordinary
 * bonus-and-grant pipeline, plus the milestone/activity recording every
 * other win reports through. Losers and draws pay nothing. Duel solves do
 * not count as mission puzzles in the Phase 7 counters (those queries
 * filter on mission attempts); wins count through {@code duels.winner_id}.
 */
@Service
public class DuelService {

    private static final Logger log = LoggerFactory.getLogger(DuelService.class);

    static final long WINNER_XP = 100;
    static final long WINNER_COINS = 75;
    private static final Duration DUEL_DEADLINE = Duration.ofHours(24);
    private static final int RECENT_LIMIT = 20;

    private final DuelRepository duels;
    private final PuzzleAttemptRepository attempts;
    private final PuzzleService puzzles;
    private final UserRepository users;
    private final FriendRequestRepository friendRequests;
    private final PlayerProfileRepository profiles;
    private final MilestoneRewardService milestoneRewards;
    private final PlayerMilestoneService milestoneService;
    private final ActivityService activity;
    private final DuelSocketRegistry socketRegistry;
    private final ObjectMapper objectMapper;
    private final BusinessCalendar calendar;
    private final Clock clock;

    @Autowired
    public DuelService(DuelRepository duels,
                       PuzzleAttemptRepository attempts,
                       PuzzleService puzzles,
                       UserRepository users,
                       FriendRequestRepository friendRequests,
                       PlayerProfileRepository profiles,
                       MilestoneRewardService milestoneRewards,
                       PlayerMilestoneService milestoneService,
                       ActivityService activity,
                       DuelSocketRegistry socketRegistry,
                       ObjectMapper objectMapper,
                       BusinessCalendar calendar) {
        this(duels, attempts, puzzles, users, friendRequests, profiles,
                milestoneRewards, milestoneService, activity, socketRegistry, objectMapper,
                calendar, Clock.systemUTC());
    }

    DuelService(DuelRepository duels,
                PuzzleAttemptRepository attempts,
                PuzzleService puzzles,
                UserRepository users,
                FriendRequestRepository friendRequests,
                PlayerProfileRepository profiles,
                MilestoneRewardService milestoneRewards,
                PlayerMilestoneService milestoneService,
                ActivityService activity,
                DuelSocketRegistry socketRegistry,
                ObjectMapper objectMapper,
                BusinessCalendar calendar,
                Clock clock) {
        this.duels = duels;
        this.attempts = attempts;
        this.puzzles = puzzles;
        this.users = users;
        this.friendRequests = friendRequests;
        this.profiles = profiles;
        this.milestoneRewards = milestoneRewards;
        this.milestoneService = milestoneService;
        this.activity = activity;
        this.socketRegistry = socketRegistry;
        this.objectMapper = objectMapper;
        this.calendar = calendar;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ create

    /**
     * Challenges an accepted friend to a duel on the caller's terms.
     *
     * @throws DuelException     opponent unknown/disabled (404), self (400), not friends (400)
     * @throws ConflictException a duel between this pair is already open
     */
    @Transactional
    public DuelResponse create(UUID callerId, UUID opponentId, PuzzleType type, MissionDifficulty difficulty) {
        if (opponentId.equals(callerId)) {
            throw DuelException.selfDuel();
        }
        User opponent = users.findById(opponentId)
                .filter(User::isEnabled)
                .orElseThrow(DuelException::playerNotFound);
        if (friendRequests.findAcceptedBetween(callerId, opponentId).isEmpty()) {
            throw DuelException.notFriends();
        }
        if (duels.countOpenBetween(callerId, opponentId) > 0) {
            throw new ConflictException("You already have an open duel with this player");
        }
        Duel duel = duels.save(new Duel(UUID.randomUUID(), callerId, opponentId, type, difficulty));
        log.info("Player {} challenged {} to a {} duel ({})", callerId, opponent.getUsername(), type, difficulty);
        return view(duel, callerId, namesOf(duel), attemptsOf(duel.getId()));
    }

    /**
     * Creates an already-active duel from a matchmaking pairing (Phase 14).
     * Entering the queue is the consent an accept would otherwise represent,
     * so no PENDING step exists; the earlier waiter is the challenger.
     * Callers (the matchmaking service) have already validated the pairing.
     */
    @Transactional
    public Duel createFromMatchmaking(UUID challengerId, UUID opponentId,
                                      PuzzleType type, MissionDifficulty difficulty) {
        Duel duel = new Duel(UUID.randomUUID(), challengerId, opponentId, type, difficulty);
        duel.activate(clock.instant());
        Duel saved = duels.save(duel);
        notifyState(saved);
        return saved;
    }

    // ------------------------------------------------------------------- reads

    /** The caller's recent duels, lazily resolving any that are due. */
    @Transactional
    public List<DuelResponse> mine(UUID callerId) {
        List<Duel> recent = duels.findByChallengerIdOrOpponentIdOrderByCreatedAtDesc(
                callerId, callerId, PageRequest.of(0, RECENT_LIMIT));
        Instant now = clock.instant();
        List<DuelResponse> responses = new ArrayList<>(recent.size());
        for (Duel duel : recent) {
            if (duel.getStatus() == DuelStatus.ACTIVE) {
                Duel locked = duels.findByIdForUpdate(duel.getId()).orElse(duel);
                resolveIfDue(locked, now);
                responses.add(view(locked, callerId, namesOf(locked), attemptsOf(locked.getId())));
            } else {
                responses.add(view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())));
            }
        }
        return responses;
    }

    /**
     * The caller's head-to-head record against one opponent (Phase 25),
     * derived from their decided duels in either direction. Any player the
     * caller has actually faced - a friend or a matchmaking rival - can be
     * queried; pairing with someone never met simply reads as zeroes, and
     * knowing an opponent's id at all requires having encountered them.
     *
     * @throws DuelException unknown/disabled opponent (404), or the caller themself (400)
     */
    @Transactional(readOnly = true)
    public HeadToHeadResponse headToHead(UUID callerId, UUID opponentId) {
        if (callerId.equals(opponentId)) {
            throw DuelException.selfDuel();
        }
        User opponent = users.findById(opponentId)
                .filter(User::isEnabled)
                .orElseThrow(DuelException::playerNotFound);

        List<Duel> decided = duels.findDecidedBetween(callerId, opponentId);
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(List.of(callerId, opponentId))
                .forEach(user -> names.put(user.getId(), user.getUsername()));

        long wins = 0;
        long losses = 0;
        long draws = 0;
        String streakType = "NONE";
        long streakCount = 0;
        List<HeadToHeadResponse.Meeting> meetings = new ArrayList<>();
        // Per-season splits (Phase 33), keyed by tournament week Monday.
        java.util.TreeMap<java.time.LocalDate, long[]> bySeason = new java.util.TreeMap<>();
        for (Duel duel : decided) {
            String outcome = duel.getWinnerId() == null ? "DRAW"
                    : duel.getWinnerId().equals(callerId) ? "WIN" : "LOSS";
            if (outcome.equals("WIN")) {
                wins++;
            } else if (outcome.equals("LOSS")) {
                losses++;
            } else {
                draws++;
            }
            if (meetings.isEmpty()) {
                streakType = outcome;
            }
            if (outcome.equals(streakType)) {
                streakCount++;
            }
            Instant decidedAt = duel.getCompletedAt() != null ? duel.getCompletedAt()
                    : duel.getActivatedAt() != null ? duel.getActivatedAt() : duel.getCreatedAt();
            if (decidedAt != null) {
                var seasonStart = calendar.seasonStartOf(
                        java.time.LocalDate.ofInstant(decidedAt, calendar.zone()));
                long[] split = bySeason.computeIfAbsent(seasonStart, key -> new long[4]);
                split[0]++;
                if (outcome.equals("WIN")) {
                    split[1]++;
                } else if (outcome.equals("LOSS")) {
                    split[2]++;
                } else {
                    split[3]++;
                }
            }
            if (meetings.size() < 5) {
                meetings.add(new HeadToHeadResponse.Meeting(
                        duel.getId(),
                        duel.getCompletedAt(),
                        duel.getWinnerId() == null ? null : names.get(duel.getWinnerId()),
                        duel.getPuzzleType().name(),
                        duel.getDifficulty().name(),
                        duel.getStatus().name()));
            }
        }

        long played = decided.size();
        double winRate = played == 0 ? 0.0 : (double) wins / played;
        List<HeadToHeadResponse.SeasonSplit> seasons = bySeason.descendingMap().entrySet().stream()
                .map(entry -> new HeadToHeadResponse.SeasonSplit(
                        entry.getKey(), entry.getValue()[0], entry.getValue()[1],
                        entry.getValue()[2], entry.getValue()[3]))
                .toList();
        return new HeadToHeadResponse(
                opponentId,
                opponent.getUsername(),
                played,
                wins,
                losses,
                draws,
                winRate,
                streakType,
                streakCount,
                meetings.isEmpty() ? null : meetings.get(0),
                meetings,
                seasons);
    }

    /** One duel as a participant sees it, resolving expiry on the way. */
    @Transactional
    public DuelPlayResponse get(UUID callerId, UUID duelId) {
        Duel duel = lockParticipantDuel(callerId, duelId);
        resolveIfDue(duel, clock.instant());
        duels.save(duel);
        PuzzleAttempt mine = attemptOf(duel.getId(), callerId);
        var puzzle = mine != null && mine.getStatus() == PuzzleAttemptStatus.ACTIVE
                ? puzzles.viewOf(mine) : null;
        return new DuelPlayResponse(view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), puzzle);
    }

    // --------------------------------------------------------------- lifecycle

    /** Accepts a pending challenge addressed to the caller; both clocks can now start. */
    @Transactional
    public DuelResponse accept(UUID callerId, UUID duelId) {
        Duel duel = lockParticipantDuel(callerId, duelId);
        if (!duel.getOpponentId().equals(callerId)) {
            throw DuelException.duelNotFound();
        }
        if (duel.getStatus() != DuelStatus.PENDING) {
            throw DuelException.notPending();
        }
        duel.activate(clock.instant());
        Duel saved = duels.save(duel);
        DuelResponse response = view(saved, callerId, namesOf(saved), attemptsOf(saved.getId()));
        notifyState(saved);
        return response;
    }

    /** Declines a pending challenge addressed to the caller. */
    @Transactional
    public DuelResponse decline(UUID callerId, UUID duelId) {
        Duel duel = lockParticipantDuel(callerId, duelId);
        if (!duel.getOpponentId().equals(callerId)) {
            throw DuelException.duelNotFound();
        }
        if (duel.getStatus() != DuelStatus.PENDING) {
            throw DuelException.notPending();
        }
        duel.decline();
        Duel saved = duels.save(duel);
        DuelResponse response = view(saved, callerId, namesOf(saved), attemptsOf(saved.getId()));
        notifyState(saved);
        return response;
    }

    /**
     * Starts (or re-reads) the caller's side of an active duel. Idempotent:
     * calling again while the puzzle is live returns the same challenge,
     * which is what makes a page reload free.
     */
    @Transactional
    public DuelPlayResponse start(UUID callerId, UUID duelId) {
        Duel duel = lockParticipantDuel(callerId, duelId);
        Instant now = clock.instant();
        resolveIfDue(duel, now);
        duels.save(duel);

        PuzzleAttempt mine = attemptOf(duel.getId(), callerId);
        if (mine == null && duel.getStatus() == DuelStatus.ACTIVE) {
            GeneratedPuzzle generated = puzzles.generate(duel.getPuzzleType(), duel.getDifficulty());
            mine = attempts.save(PuzzleAttempt.forDuel(
                    UUID.randomUUID(), callerId, duel.getId(), UUID.randomUUID(),
                    duel.getPuzzleType(), duel.getDifficulty(), generated.seed(),
                    now, now.plus(generated.window())));
        }
        var puzzle = mine != null && mine.getStatus() == PuzzleAttemptStatus.ACTIVE
                ? puzzles.viewOf(mine) : null;
        DuelPlayResponse response = new DuelPlayResponse(
                view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), puzzle);
        notifyState(duel);
        return response;
    }

    /**
     * Submits the caller's answer. Correct answers are recorded with their
     * elapsed time; the duel decides when both sides' outcomes are known,
     * a wrong answer or an expired window ends it immediately.
     */
    @Transactional
    public DuelSubmitResponse submit(UUID callerId, UUID duelId, UUID puzzleId, String answer) {
        Duel duel = lockParticipantDuel(callerId, duelId);
        Instant now = clock.instant();
        resolveIfDue(duel, now);
        duels.save(duel);

        PuzzleAttempt mine = attempts.findByPuzzleIdForUpdate(puzzleId)
                .filter(attempt -> duel.getId().equals(attempt.getDuelId()) && callerId.equals(attempt.getUserId()))
                .orElseThrow(DuelException::puzzleNotFound);

        if (mine.getStatus() == PuzzleAttemptStatus.SUCCEEDED) {
            // Idempotent replay: report the state, pay nothing again.
            DuelSubmitResponse replay = new DuelSubmitResponse(
                    view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), outcomeFor(duel, callerId));
            notifyState(duel);
            return replay;
        }
        if (!mine.getStatus().isSubmittable()) {
            throw new ConflictException("This puzzle has already been answered");
        }
        if (duel.getStatus() != DuelStatus.ACTIVE) {
            throw DuelException.notActive();
        }

        if (mine.isExpiredAt(now)) {
            mine.expire(now);
            attempts.save(mine);
            resolveAfterAttemptEnd(duel, now);
            DuelSubmitResponse expired = new DuelSubmitResponse(
                    view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), outcomeFor(duel, callerId));
            notifyState(duel);
            return expired;
        }

        boolean correct = puzzles.isCorrect(
                mine.getPuzzleType(), mine.getDifficulty(), mine.getSeed(), answer);
        mine.submit(correct ? PuzzleAttemptStatus.SUCCEEDED : PuzzleAttemptStatus.FAILED, now);
        attempts.save(mine);
        log.info("Duel {}: {} answered {} ({})", duel.getId(), callerId,
                correct ? "correctly" : "incorrectly", mine.getPuzzleType());

        if (!correct) {
            completeDuel(duel, otherOf(duel, callerId), now, false);
            return new DuelSubmitResponse(view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), "INCORRECT");
        }

        resolveAfterAttemptEnd(duel, now);
        DuelSubmitResponse result = new DuelSubmitResponse(
                view(duel, callerId, namesOf(duel), attemptsOf(duel.getId())), outcomeFor(duel, callerId));
        notifyState(duel);
        return result;
    }

    // ------------------------------------------------------------------ decide

    /**
     * Decides an active duel whose attempts have outcomes to compare:
     * both solved (faster wins, ties draw), one solved and the other spent
     * (solver wins), or both spent (draw). No-op while either side can
     * still play.
     */
    private void resolveAfterAttemptEnd(Duel duel, Instant now) {
        if (duel.getStatus() != DuelStatus.ACTIVE) {
            return;
        }
        List<PuzzleAttempt> sideAttempts = attemptsOf(duel.getId());
        PuzzleAttempt challengerAttempt = byUser(sideAttempts, duel.getChallengerId());
        PuzzleAttempt opponentAttempt = byUser(sideAttempts, duel.getOpponentId());
        boolean challengerSolved = isSolved(challengerAttempt);
        boolean opponentSolved = isSolved(opponentAttempt);
        boolean challengerSpent = isSpent(challengerAttempt);
        boolean opponentSpent = isSpent(opponentAttempt);

        if (challengerSolved && opponentSolved) {
            long challengerElapsed = elapsedSeconds(challengerAttempt);
            long opponentElapsed = elapsedSeconds(opponentAttempt);
            UUID winner = challengerElapsed < opponentElapsed ? duel.getChallengerId()
                    : opponentElapsed < challengerElapsed ? duel.getOpponentId() : null;
            completeDuel(duel, winner, now, false);
        } else if (challengerSolved && opponentSpent) {
            completeDuel(duel, duel.getChallengerId(), now, false);
        } else if (opponentSolved && challengerSpent) {
            completeDuel(duel, duel.getOpponentId(), now, false);
        } else if (challengerSpent && opponentSpent) {
            completeDuel(duel, null, now, false);
        } else if (challengerSpent && opponentAttempt == null) {
            // Spent their one puzzle before the opponent even started: a forfeit.
            completeDuel(duel, duel.getOpponentId(), now, false);
        } else if (opponentSpent && challengerAttempt == null) {
            completeDuel(duel, duel.getChallengerId(), now, false);
        }
    }

    /**
     * Lazy expiry: closes attempts whose windows have passed, then applies
     * the same decision rules, and finally the 24h duel deadline (lone
     * solver wins by forfeit; otherwise the duel expires unresolved).
     * Anchored to the instants that actually passed, so a duel abandoned
     * yesterday is already yesterday's result when next read.
     */
    private void resolveIfDue(Duel duel, Instant now) {
        if (duel.getStatus() != DuelStatus.ACTIVE) {
            return;
        }
        for (PuzzleAttempt attempt : attemptsOf(duel.getId())) {
            if (attempt.getStatus() == PuzzleAttemptStatus.ACTIVE && attempt.isExpiredAt(now)) {
                attempt.expire(now);
                attempts.save(attempt);
            }
        }
        resolveAfterAttemptEnd(duel, now);
        if (duel.getStatus() != DuelStatus.ACTIVE) {
            return;
        }
        boolean pastDeadline = duel.getActivatedAt() != null
                && !now.isBefore(duel.getActivatedAt().plus(DUEL_DEADLINE));
        if (pastDeadline) {
            List<PuzzleAttempt> sideAttempts = attemptsOf(duel.getId());
            PuzzleAttempt challengerAttempt = byUser(sideAttempts, duel.getChallengerId());
            PuzzleAttempt opponentAttempt = byUser(sideAttempts, duel.getOpponentId());
            UUID winner = null;
            if (isSolved(challengerAttempt) && !isSolved(opponentAttempt)) {
                winner = duel.getChallengerId();
            } else if (isSolved(opponentAttempt) && !isSolved(challengerAttempt)) {
                winner = duel.getOpponentId();
            }
            completeDuel(duel, winner, now, true);
        }
    }

    /**
     * Transitions a duel to its final state and, when there is a winner,
     * pays them. Runs under the duel lock taken by every caller, and checks
     * the status again here, so concurrent resolutions cannot pay twice.
     */
    private void completeDuel(Duel duel, UUID winner, Instant now, boolean expired) {
        if (duel.getStatus() != DuelStatus.ACTIVE) {
            return;
        }
        if (expired) {
            duel.expire(winner, now);
        } else {
            duel.complete(winner, now);
        }
        duels.save(duel);
        if (winner == null) {
            log.info("Duel {} drawn ({})", duel.getId(), duel.getStatus());
            notifyState(duel);
            return;
        }

        UUID loser = otherOf(duel, winner);
        PlayerProfile winnerProfile = profiles.findByUserIdForUpdate(winner)
                .orElseThrow(() -> new IllegalStateException("Winner profile not found: " + winner));
        MilestoneRewardService.Payout payout = milestoneRewards.pay(
                winnerProfile, new Reward(WINNER_XP, WINNER_COINS));
        profiles.save(winnerProfile);
        milestoneService.duelWon(winner, winnerProfile, payout.experience(), payout.coins());
        profiles.save(winnerProfile);
        activity.record(winner, ActivityType.DUEL_WON,
                "Won a duel against " + namesOf(duel).getOrDefault(loser, "unknown"));
        notifyState(duel);
        log.info("Duel {} decided: winner {} (+{} xp, +{} coins) via {}",
                duel.getId(), winner, payout.experience(), payout.coins(), duel.getStatus());
    }

    // ------------------------------------------------------------------ helpers

    private Duel lockParticipantDuel(UUID callerId, UUID duelId) {
        Duel duel = duels.findByIdForUpdate(duelId).orElseThrow(DuelException::duelNotFound);
        if (!duel.isParticipant(callerId)) {
            throw DuelException.duelNotFound();
        }
        return duel;
    }

    private List<PuzzleAttempt> attemptsOf(UUID duelId) {
        return attempts.findByDuelId(duelId);
    }

    private PuzzleAttempt attemptOf(UUID duelId, UUID userId) {
        return byUser(attemptsOf(duelId), userId);
    }

    private static PuzzleAttempt byUser(List<PuzzleAttempt> sideAttempts, UUID userId) {
        return sideAttempts.stream().filter(attempt -> attempt.getUserId().equals(userId)).findFirst().orElse(null);
    }

    private static boolean isSolved(PuzzleAttempt attempt) {
        return attempt != null && attempt.getStatus() == PuzzleAttemptStatus.SUCCEEDED;
    }

    /**
     * Ended badly: answered wrong or expired. Distinct from merely
     * non-submittable — a solved puzzle is also finished, but it is a good
     * ending, and conflating the two would forfeit a duel the moment its
     * first correct answer arrives.
     */
    private static boolean isSpent(PuzzleAttempt attempt) {
        return attempt != null
                && (attempt.getStatus() == PuzzleAttemptStatus.FAILED
                || attempt.getStatus() == PuzzleAttemptStatus.EXPIRED);
    }

    private static UUID otherOf(Duel duel, UUID userId) {
        return duel.getChallengerId().equals(userId) ? duel.getOpponentId() : duel.getChallengerId();
    }

    private static long elapsedSeconds(PuzzleAttempt attempt) {
        Instant end = attempt.getStatus() == PuzzleAttemptStatus.EXPIRED
                ? attempt.getExpiresAt() : attempt.getSubmittedAt();
        return Duration.between(attempt.getStartedAt(), end).getSeconds();
    }

    /**
     * Pushes the duel's new state to both participants' live sockets (if
     * any), each in their own perspective. Best-effort: a broadcast failure
     * never fails the transition that caused it — REST reads remain the
     * source of truth clients fall back to.
     */
    private void notifyState(Duel duel) {
        if (socketRegistry == null || objectMapper == null) {
            return;
        }
        try {
            Map<UUID, String> names = namesOf(duel);
            List<PuzzleAttempt> sideAttempts = attemptsOf(duel.getId());
            for (UUID participant : List.of(duel.getChallengerId(), duel.getOpponentId())) {
                DuelSocketMessage message = new DuelSocketMessage(
                        "DUEL_STATE", duel.getId(), view(duel, participant, names, sideAttempts), null, null, null);
                socketRegistry.sendToUser(participant, objectMapper.writeValueAsString(message));
            }
        } catch (RuntimeException ex) {
            log.debug("Failed to broadcast duel {} state: {}", duel.getId(), ex.toString());
        }
    }

    private String outcomeFor(Duel duel, UUID callerId) {
        if (duel.getStatus() == DuelStatus.ACTIVE) {
            return "WAITING_FOR_OPPONENT";
        }
        if (duel.getWinnerId() == null) {
            return "DRAW";
        }
        return duel.getWinnerId().equals(callerId) ? "WON" : "LOST";
    }

    private Map<UUID, String> namesOf(Duel duel) {
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(List.of(duel.getChallengerId(), duel.getOpponentId()))
                .forEach(user -> names.put(user.getId(), user.getUsername()));
        return names;
    }

    private DuelResponse view(Duel duel, UUID callerId, Map<UUID, String> names, List<PuzzleAttempt> sideAttempts) {
        UUID opponentId = otherOf(duel, callerId);
        PuzzleAttempt mine = byUser(sideAttempts, callerId);
        PuzzleAttempt theirs = byUser(sideAttempts, opponentId);
        return new DuelResponse(
                duel.getId(),
                duel.getChallengerId(),
                names.getOrDefault(duel.getChallengerId(), "unknown"),
                duel.getOpponentId(),
                names.getOrDefault(duel.getOpponentId(), "unknown"),
                duel.getPuzzleType().name(),
                duel.getDifficulty().name(),
                duel.getStatus().name(),
                duel.getWinnerId() == null ? null : names.getOrDefault(duel.getWinnerId(), "unknown"),
                duel.getCreatedAt(),
                duel.getActivatedAt(),
                duel.getCompletedAt(),
                mine == null ? null : mine.getStatus().name(),
                mine == null || mine.getStatus() == PuzzleAttemptStatus.ACTIVE ? null : elapsedSeconds(mine),
                theirs == null ? "NOT_STARTED" : theirs.getStatus().name(),
                theirs == null || theirs.getStatus() == PuzzleAttemptStatus.ACTIVE ? null : elapsedSeconds(theirs));
    }
}
