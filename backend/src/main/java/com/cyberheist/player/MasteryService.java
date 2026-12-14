package com.cyberheist.player;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.dto.FamilyMasteryResponse;
import com.cyberheist.player.dto.MasteryOverviewResponse;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adaptive mastery derivation (Phase 123).
 *
 * <p>Rivals pick the next question from a fixed catalogue or a grade
 * band; this service instead estimates what <em>this</em> player
 * knows per puzzle family from their own submitted mission attempts
 * and points practice at the weakest evidence. Mastery is the
 * difficulty-weighted solve rate discounted by volume
 * ({@code min(1, attempts/20)}): three lucky solves read as
 * emerging, never as mastery. Expired attempts are excluded - they
 * measure the clock, not knowledge. The trend compares the weighted
 * accuracy of the older and newer halves of the family's history.
 * Everything is derived on read from the attempt rows, so the model
 * can never drift from the history that produced it.
 */
@Service
public class MasteryService {

    /** Attempts needed before a trend means anything. */
    private static final int TREND_MIN_ATTEMPTS = 6;

    /** Attempts at which the volume discount stops biting. */
    private static final double FULL_EVIDENCE_ATTEMPTS = 20.0;

    /** Weighted-accuracy gap that counts as a trend. */
    private static final double TREND_THRESHOLD = 0.10;

    private final PuzzleAttemptRepository attempts;

    public MasteryService(PuzzleAttemptRepository attempts) {
        this.attempts = attempts;
    }

    @Transactional(readOnly = true)
    public MasteryOverviewResponse overview(UUID userId) {
        List<PuzzleAttempt> submitted = attempts.findSubmittedMissionAttempts(userId).stream()
                .filter(attempt -> attempt.getStatus() == PuzzleAttemptStatus.SUCCEEDED
                        || attempt.getStatus() == PuzzleAttemptStatus.FAILED)
                .toList();

        Map<PuzzleType, List<PuzzleAttempt>> byFamily = new EnumMap<>(PuzzleType.class);
        for (PuzzleAttempt attempt : submitted) {
            byFamily.computeIfAbsent(attempt.getPuzzleType(), type -> new ArrayList<>()).add(attempt);
        }

        List<FamilyMasteryResponse> families = new ArrayList<>();
        long masterySum = 0;
        int attemptedFamilies = 0;
        for (PuzzleType type : PuzzleType.values()) {
            List<PuzzleAttempt> history = byFamily.getOrDefault(type, List.of());
            FamilyMasteryResponse entry = summarize(type, history);
            families.add(entry);
            if (entry.attempts() > 0) {
                attemptedFamilies++;
                masterySum += entry.mastery();
            }
        }

        families.sort(Comparator
                .comparing((FamilyMasteryResponse f) -> f.attempts() == 0)
                .thenComparingInt(FamilyMasteryResponse::mastery)
                .thenComparing(FamilyMasteryResponse::label));

        int overall = attemptedFamilies == 0 ? 0 : (int) Math.round((double) masterySum / attemptedFamilies);
        return new MasteryOverviewResponse(overall, attemptedFamilies, families);
    }

    private FamilyMasteryResponse summarize(PuzzleType type, List<PuzzleAttempt> history) {
        long solves = history.stream().filter(a -> a.getStatus() == PuzzleAttemptStatus.SUCCEEDED).count();
        double accuracy = weightedAccuracy(history);
        double volumeFactor = Math.min(1.0, history.size() / FULL_EVIDENCE_ATTEMPTS);
        int mastery = (int) Math.round(100 * accuracy * volumeFactor);
        return new FamilyMasteryResponse(
                type.name(),
                type.label(),
                history.size(),
                solves,
                mastery,
                trend(history),
                recommendedDifficulty(history.isEmpty(), mastery).name());
    }

    /** Difficulty-weighted solve rate: an ELITE solve outweighs an EASY one. */
    private static double weightedAccuracy(List<PuzzleAttempt> history) {
        if (history.isEmpty()) {
            return 0;
        }
        double weightedSolves = 0;
        double weightedAttempts = 0;
        for (PuzzleAttempt attempt : history) {
            double weight = attempt.getDifficulty().ordinal() + 1;
            weightedAttempts += weight;
            if (attempt.getStatus() == PuzzleAttemptStatus.SUCCEEDED) {
                weightedSolves += weight;
            }
        }
        return weightedSolves / weightedAttempts;
    }

    private static String trend(List<PuzzleAttempt> history) {
        if (history.size() < TREND_MIN_ATTEMPTS) {
            return "INSUFFICIENT_DATA";
        }
        int half = history.size() / 2;
        double older = weightedAccuracy(history.subList(0, half));
        double newer = weightedAccuracy(history.subList(half, history.size()));
        if (newer - older > TREND_THRESHOLD) {
            return "IMPROVING";
        }
        if (older - newer > TREND_THRESHOLD) {
            return "DECLINING";
        }
        return "STEADY";
    }

    private static MissionDifficulty recommendedDifficulty(boolean unattempted, int mastery) {
        if (unattempted || mastery < 35) {
            return MissionDifficulty.EASY;
        }
        if (mastery < 60) {
            return MissionDifficulty.MEDIUM;
        }
        if (mastery < 80) {
            return MissionDifficulty.HARD;
        }
        return MissionDifficulty.ELITE;
    }
}
