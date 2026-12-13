package com.cyberheist.puzzle.provider;

import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleProvider;
import com.cyberheist.puzzle.PuzzleType;
import java.util.List;
import java.util.Random;
import org.springframework.stereotype.Component;

/**
 * Interest puzzles (Phase 114): simple interest and its ledger
 * relatives.
 *
 * <p>EASY asks for the interest itself, MEDIUM for the total after
 * it is added, HARD recovers the rate from principal, interest and
 * years, and ELITE recovers the principal. Principals are drawn in
 * whole hundreds and rates in whole percents, so every answer is a
 * whole number of dollars (or a whole percent) built by exact
 * arithmetic and re-derived on submission like every family;
 * distractors nudge the figure by a plausible slip.
 */
@Component
public class InterestPuzzleProvider implements PuzzleProvider {

    private static final int OPTION_COUNT = 4;

    /** Offsets a plausible slip lands on. */
    private static final int[] DELTAS = {-100, -25, -10, -5, -2, -1, 1, 2, 5, 10, 25, 100};

    @Override
    public PuzzleType type() {
        return PuzzleType.INTEREST;
    }

    @Override
    public PuzzleChallenge create(MissionDifficulty difficulty, long seed) {
        Random random = new Random(seed);
        // Small adjacent seeds make java.util.Random's first draw strongly
        // correlated; one warm-up draw decorrelates the choices below.
        random.nextInt();

        int principal;
        int rate;
        int years;
        String title;
        String question;
        int answerValue;
        boolean percentAnswer;
        List<String> tokens;
        switch (difficulty) {
            case EASY -> {
                principal = (1 + random.nextInt(20)) * 100;
                rate = 2 + random.nextInt(11);
                years = 2 + random.nextInt(9);
                int interest = principal * rate * years / 100;
                title = "Simple interest";
                question = "Find the simple interest earned.";
                answerValue = interest;
                percentAnswer = false;
                tokens = List.of(money("Principal", principal), rateToken(rate), yearsToken(years), "?");
            }
            case MEDIUM -> {
                principal = (1 + random.nextInt(40)) * 100;
                rate = 3 + random.nextInt(15);
                years = 2 + random.nextInt(13);
                int interest = principal * rate * years / 100;
                title = "Total amount";
                question = "Find the total amount after the interest is added.";
                answerValue = principal + interest;
                percentAnswer = false;
                tokens = List.of(money("Principal", principal), rateToken(rate), yearsToken(years), "?");
            }
            case HARD -> {
                principal = (1 + random.nextInt(40)) * 100;
                rate = 3 + random.nextInt(15);
                years = 2 + random.nextInt(13);
                int interest = principal * rate * years / 100;
                title = "Find the rate";
                question = "Find the annual interest rate.";
                answerValue = rate;
                percentAnswer = true;
                tokens = List.of(money("Principal", principal), money("Interest", interest), yearsToken(years), "?");
            }
            case ELITE -> {
                principal = (1 + random.nextInt(60)) * 100;
                rate = 4 + random.nextInt(16);
                years = 3 + random.nextInt(17);
                int interest = principal * rate * years / 100;
                title = "Find the principal";
                question = "Find the principal amount borrowed.";
                answerValue = principal;
                percentAnswer = false;
                tokens = List.of(money("Interest", interest), rateToken(rate), yearsToken(years), "?");
            }
            default -> throw new IllegalStateException("Unknown difficulty " + difficulty);
        }

        String answer = percentAnswer ? answerValue + "%" : "$" + answerValue;
        List<String> options = PuzzleGeneratorSupport.optionsWithAnswer(random, answer, OPTION_COUNT, guard -> {
            int candidate = answerValue + DELTAS[random.nextInt(DELTAS.length)];
            if (candidate <= 0) {
                return null;
            }
            return percentAnswer ? candidate + "%" : "$" + candidate;
        });

        return new PuzzleChallenge(
                PuzzleType.INTEREST,
                title,
                question,
                tokens,
                options,
                answer);
    }

    private static String money(String label, int value) {
        return label + ": $" + value;
    }

    private static String rateToken(int rate) {
        return "Rate: " + rate + "%";
    }

    private static String yearsToken(int years) {
        return "Years: " + years;
    }

    @Override
    public int timeLimitSeconds(MissionDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> 120;
            case MEDIUM -> 150;
            case HARD -> 180;
            case ELITE -> 210;
        };
    }
}
