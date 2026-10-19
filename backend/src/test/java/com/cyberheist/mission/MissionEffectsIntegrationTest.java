package com.cyberheist.mission;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.shop.EquipmentSlot;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The two mission effects that change how a mission is actually played:
 * mission speed shortens the puzzle window, and the puzzle bonus raises the XP
 * paid for solving one.
 *
 * <p>Every test drives the real HTTP loop - start, derive the answer from the
 * stored seed, submit - so what is asserted here is what a player experiences.
 * Where a test needs a loadout stronger than a new account starts with, it
 * reaches out for it through the real shop and skill endpoints rather than
 * writing a bonus into the database.
 *
 * <h2>The numbers used throughout</h2>
 * <ul>
 *   <li>{@code RECON_PERIMETER} is a SEQUENCE/EASY mission with a 50 XP,
 *       25 coin reward, which is the catalogue base every XP assertion starts
 *       from.</li>
 *   <li>The SEQUENCE provider ships a {@code 120}s window on EASY, so 5% is
 *       {@code 114}s, 15% is {@code 102}s, 25% is {@code 90}s and the 30%
 *       ceiling would be {@code 84}s.</li>
 * </ul>
 *
 * <h2>Scope: missions, not boss stages</h2>
 * <p>A boss stage's window is the stage budget that the encounter was designed
 * around, so mission speed deliberately does not touch it. Likewise a boss's
 * victory XP is paid for defeating the encounter rather than for the final
 * keystroke, so it is not a solved-puzzle reward either. Both exclusions are
 * asserted in the boss tests; this class covers the mission side.
 */
class MissionEffectsIntegrationTest extends IntegrationTestSupport {

    /** SEQUENCE missions on EASY ship a 120s base window in the provider. */
    private static final int SEQUENCE_EASY_BASE_SECONDS = 120;

    /**
     * Asserts the three representations of one deadline agree.
     *
     * <p>The window is written to the attempt row once and every reader derives
     * from it: the start response, the active-puzzle endpoint the client polls,
     * and the stored instants themselves. If they ever disagreed the server
     * would reject a submission the countdown said was still live, so this is
     * the regression guard for "no drift between the three".
     */
    private void assertWindowIsConsistent(String token, String email, String missionCode,
                                          int expectedSeconds) throws Exception {
        UUID mission = missionId(missionCode);
        JsonNode started = startMission(token, missionCode).path("puzzle");

        assertThat(started.path("timeLimitSeconds").asInt())
                .as("start response window for %s", missionCode)
                .isEqualTo(expectedSeconds);

        PuzzleAttempt row = latestPuzzle(email, mission);
        assertThat(Duration.between(row.getStartedAt(), row.getExpiresAt()))
                .as("window stored on the attempt row")
                .isEqualTo(Duration.ofSeconds(expectedSeconds));

        assertThat(Instant.parse(started.path("expiresAt").asText()).toEpochMilli())
                .as("start response deadline is the stored deadline")
                .isEqualTo(row.getExpiresAt().toEpochMilli());

        JsonNode active = getData(token, "/api/v1/player/missions/" + mission + "/puzzle");
        assertThat(active.path("timeLimitSeconds").asInt())
                .as("window the active-puzzle endpoint reports")
                .isEqualTo(expectedSeconds);
        assertThat(Instant.parse(active.path("expiresAt").asText()).toEpochMilli())
                .as("active-puzzle deadline is the stored deadline")
                .isEqualTo(row.getExpiresAt().toEpochMilli());
    }

    /** Unlocks every level of a skill, asserting each one lands. */
    private void maxOut(String token, String code) throws Exception {
        for (int level = 1; level <= 5; level++) {
            JsonNode skill = findSkill(skillTree(token), code);
            assertThat(skill.path("currentLevel").asInt()).as("%s at level %d", code, level - 1)
                    .isEqualTo(level - 1);
            unlockSkill(token, skillId(code));
        }
    }

    @Nested
    @DisplayName("mission speed shortens the puzzle window")
    class MissionSpeed {

        @Test
        @DisplayName("the starter laptop trims a new player's window by 5%")
        void starterGearAppliesToEveryNewPlayer() throws Exception {
            String email = "speed-starter@example.com";
            String token = signInNewPlayer("speed_starter", email);

            // No action taken: the free BASIC_LAPTOP is equipped at registration.
            assertWindowIsConsistent(token, email, "RECON_PERIMETER", 114);
        }

        @Test
        @DisplayName("with nothing equipped the window is the provider's base")
        void anUnequippedPlayerGetsTheBaseWindow() throws Exception {
            String email = "speed-bare@example.com";
            String token = signInNewPlayer("speed_bare", email);
            unequip(token, EquipmentSlot.MAIN_DEVICE);

            assertWindowIsConsistent(token, email, "RECON_PERIMETER", SEQUENCE_EASY_BASE_SECONDS);
        }

        @Test
        @DisplayName("maxed RAPID_EXECUTION adds 10%, stacking with the starter laptop")
        void skillCurveAppliesOnTopOfEquipment() throws Exception {
            String email = "speed-max-skill@example.com";
            String token = signInNewPlayer("speed_max_skill", email);
            setSkillPoints(email, 20);

            // 5% (BASIC_LAPTOP) + 10% (RAPID_EXECUTION level 5) = 15%.
            maxOut(token, "RAPID_EXECUTION");

            assertWindowIsConsistent(token, email, "RECON_PERIMETER", 102);
        }

        @Test
        @DisplayName("the strongest legal loadout reaches 25% and stays above the 30% ceiling")
        void theStrongestLegalLoadoutIsBelowTheCap() throws Exception {
            String email = "speed-max-gear@example.com";
            String token = signInNewPlayer("speed_max_gear", email);
            setCoins(email, 10_000);
            purchase(token, itemId("CYBER_PHANTOM_DECK"));
            equip(token, EquipmentSlot.MAIN_DEVICE,
                    ownedItem(email, "CYBER_PHANTOM_DECK").orElseThrow().getId());
            setSkillPoints(email, 20);
            maxOut(token, "RAPID_EXECUTION");

            // 15% (CYBER_PHANTOM_DECK) + 10% (RAPID_EXECUTION) = 25%, the most
            // any shipped loadout can reach. The 30% ceiling would be 84s; the
            // clamp itself is pinned by EquipmentBonusRulesTest because no
            // legal combination can prove it from the outside.
            assertWindowIsConsistent(token, email, "RECON_PERIMETER", 90);
        }

        @ParameterizedTest(name = "{0} ({1} {2}) enforces {3}s bare and {4}s geared")
        @CsvSource({
                // mission,            family,    difficulty, level, bare, geared
                "RECON_PERIMETER,     SEQUENCE, EASY,   1, 120, 114",
                "CRYPTO_TRANSMISSION, CIPHER,   EASY,   1, 240, 228",
                "NETWORK_SIGNAL,      PATTERN,  EASY,   2, 150, 143",
                "INTEL_EXTRACT,       LOGIC,    MEDIUM, 3, 210, 200",
                "EXPLOIT_WEAK_LINK,   TIMED,    HARD,   4,  25,  24"
        })
        @DisplayName("every puzzle family reports the window it enforces")
        void everyProviderFamilyAgreesWithItsDeadline(String missionCode, String family,
                                                      String difficulty, int requiredLevel,
                                                      int bareSeconds, int gearedSeconds) throws Exception {
            String slug = missionCode.toLowerCase();

            // Nothing equipped: the provider's own window, untouched by any bonus.
            String bareEmail = "speed-family-" + slug + "-bare@example.com";
            String bareToken = signInNewPlayer("speed_" + slug + "_bare", bareEmail);
            levelUpTo(bareEmail, requiredLevel);
            unequip(bareToken, EquipmentSlot.MAIN_DEVICE);
            assertWindowIsConsistent(bareToken, bareEmail, missionCode, bareSeconds);

            // The starter laptop's 5%: the same deadline, shortened. Both cases
            // assert the same three representations agree, so this pins every
            // family rather than the one EASY SEQUENCE mission.
            String gearedEmail = "speed-family-" + slug + "-geared@example.com";
            String gearedToken = signInNewPlayer("speed_" + slug + "_geared", gearedEmail);
            levelUpTo(gearedEmail, requiredLevel);
            assertWindowIsConsistent(gearedToken, gearedEmail, missionCode, gearedSeconds);
        }

        @Test
        @DisplayName("an expired window still pays nothing when speed skills are maxed")
        void expiryStillPaysNothing() throws Exception {
            String email = "speed-expiry@example.com";
            String token = signInNewPlayer("speed_expiry", email);
            setSkillPoints(email, 20);
            maxOut(token, "RAPID_EXECUTION");

            UUID mission = missionId("RECON_PERIMETER");
            startMission(token, "RECON_PERIMETER");
            PuzzleAttempt puzzle = latestPuzzle(email, mission);
            expirePuzzleWindow(puzzle.getPuzzleId());

            PlayerProfile before = profileOf(email);
            long milestonesBefore = milestoneXpFor(email);

            JsonNode rejected = submitPuzzle(token, mission, puzzle.getPuzzleId(),
                    correctAnswerFor(puzzle));

            assertThat(rejected.path("outcome").asText()).isEqualTo("EXPIRED");
            assertThat(rejected.path("rewards").path("experience").asLong()).isZero();
            assertThat(rejected.path("rewards").path("coins").asLong()).isZero();
            assertThat(rejected.path("missionCompleted").asBoolean()).isFalse();
            assertThat(rejected.path("canRetry").asBoolean()).isTrue();

            PlayerProfile after = profileOf(email);
            assertThat(after.getExperience()).as("no XP for an expired puzzle")
                    .isEqualTo(before.getExperience());
            assertThat(after.getCoins()).as("no coins for an expired puzzle")
                    .isEqualTo(before.getCoins());
            assertThat(milestoneXpFor(email))
                    .as("an expired puzzle must not unlock milestones")
                    .isEqualTo(milestonesBefore);
        }
    }

    @Nested
    @DisplayName("solved puzzles pay the puzzle bonus")
    class PuzzleBonus {

        /**
         * Solves one mission and asserts the XP and coin deltas, milestone
         * payouts included.
         *
         * @param expectedXp    what the solve itself should pay
         * @param expectedCoins what the solve itself should pay in coins
         * @return the submission body, for outcome assertions
         */
        private JsonNode solveAndAssertDeltas(String token, String email, long expectedXp,
                                              long expectedCoins) throws Exception {
            UUID mission = missionId("RECON_PERIMETER");
            startMission(token, "RECON_PERIMETER");

            PlayerProfile before = profileOf(email);
            long milestonesXpBefore = milestoneXpFor(email);
            long milestonesCoinsBefore = milestoneCoinsFor(email);

            PuzzleAttempt puzzle = latestPuzzle(email, mission);
            JsonNode solved = submitPuzzle(token, mission, puzzle.getPuzzleId(),
                    correctAnswerFor(puzzle));

            assertThat(solved.path("outcome").asText()).isEqualTo("SOLVED");
            assertThat(solved.path("alreadySolved").asBoolean()).isFalse();
            assertThat(solved.path("rewards").path("experience").asLong()).isEqualTo(expectedXp);
            assertThat(solved.path("rewards").path("coins").asLong()).isEqualTo(expectedCoins);

            long milestoneXp = milestoneXpFor(email) - milestonesXpBefore;
            long milestoneCoins = milestoneCoinsFor(email) - milestonesCoinsBefore;
            PlayerProfile after = profileOf(email);
            assertThat(after.getExperience() - before.getExperience())
                    .as("mission XP plus any milestone XP unlocked by the solve")
                    .isEqualTo(expectedXp + milestoneXp);
            assertThat(after.getCoins() - before.getCoins())
                    .as("mission coins plus any milestone coins unlocked by the solve")
                    .isEqualTo(expectedCoins + milestoneCoins);

            return solved;
        }

        @Test
        @DisplayName("a player with no puzzle bonus is paid the catalogue reward")
        void zeroSkillBoundary() throws Exception {
            // New account: CIPHER_MASTERY is unowned, so PUZZLE_BONUS is 0.
            String email = "puzzle-zero@example.com";
            String token = signInNewPlayer("puzzle_zero", email);

            solveAndAssertDeltas(token, email, 50, 25);
        }

        @Test
        @DisplayName("maxed CIPHER_MASTERY raises XP by its 10% ceiling")
        void maxLevelSkill() throws Exception {
            String email = "puzzle-mastery@example.com";
            String token = signInNewPlayer("puzzle_mastery", email);
            setSkillPoints(email, 20);

            // 2/4/6/8/10: at level 5 the contribution is 10%, not the sum.
            maxOut(token, "CIPHER_MASTERY");

            // 50 + 10% = 55. Milestone payouts must not inherit the puzzle
            // bonus, which is what the delta in the helper proves: milestone
            // rows are priced through plain applyBonuses, where this account's
            // XP bonus is zero.
            solveAndAssertDeltas(token, email, 55, 25);
            assertThat(milestoneXpFor(email))
                    .as("a solve this early should have unlocked milestones, so the "
                            + "accounting above actually exercises them")
                    .isPositive();
        }

        @Test
        @DisplayName("equipment and skill puzzle bonuses aggregate before rounding")
        void gearAndSkillStack() throws Exception {
            String email = "puzzle-gear@example.com";
            String token = signInNewPlayer("puzzle_gear", email);
            setCoins(email, 1_000);
            purchase(token, itemId("INTRUSION_SUITE"));
            equip(token, EquipmentSlot.SOFTWARE,
                    ownedItem(email, "INTRUSION_SUITE").orElseThrow().getId());
            setSkillPoints(email, 20);
            unlockSkill(token, skillId("CIPHER_MASTERY"));

            // 10% (INTRUSION_SUITE) + 2% (CIPHER_MASTERY level 1) = 12% -> 56.
            solveAndAssertDeltas(token, email, 56, 25);
        }

        @Test
        @DisplayName("an XP bonus and a puzzle bonus sum before the single rounding step")
        void experienceAndPuzzleBonusSum() throws Exception {
            String email = "puzzle-mixed@example.com";
            String token = signInNewPlayer("puzzle_mixed", email);
            setCoins(email, 1_000);
            purchase(token, itemId("BASIC_PROCESSOR"));
            equip(token, EquipmentSlot.PROCESSOR,
                    ownedItem(email, "BASIC_PROCESSOR").orElseThrow().getId());
            setSkillPoints(email, 20);
            unlockSkill(token, skillId("CIPHER_MASTERY"));

            // 5% (BASIC_PROCESSOR) + 2% (CIPHER_MASTERY level 1) = 7% -> 54,
            // computed as one multiplication. Applying the puzzle bonus to an
            // already-bonused 52.5 would give 53.6 -> 54 as well here, so the
            // single-step distinction is pinned by the rule tests; this proves
            // the two types do meet in the solve path.
            solveAndAssertDeltas(token, email, 54, 25);
        }

        @Test
        @DisplayName("a wrong answer pays no puzzle bonus")
        void wrongAnswerPaysNoBonus() throws Exception {
            String email = "puzzle-wrong@example.com";
            String token = signInNewPlayer("puzzle_wrong", email);
            setSkillPoints(email, 20);
            unlockSkill(token, skillId("CIPHER_MASTERY"));

            UUID mission = missionId("RECON_PERIMETER");
            startMission(token, "RECON_PERIMETER");

            PlayerProfile before = profileOf(email);
            long milestonesBefore = milestoneXpFor(email);
            long milestonesCoinsBefore = milestoneCoinsFor(email);

            PuzzleAttempt puzzle = latestPuzzle(email, mission);
            JsonNode rejected = submitPuzzle(token, mission, puzzle.getPuzzleId(), "DEFINITELY-WRONG");

            // The bonus is paid for solving a puzzle, so a wrong answer earns
            // nothing at all - not the catalogue reward and not the bonus.
            assertThat(rejected.path("outcome").asText()).isEqualTo("INCORRECT");
            assertThat(rejected.path("rewards").path("experience").asLong()).isZero();
            assertThat(rejected.path("rewards").path("coins").asLong()).isZero();
            assertThat(rejected.path("missionCompleted").asBoolean()).isFalse();

            PlayerProfile after = profileOf(email);
            assertThat(after.getExperience()).as("a wrong answer moves no XP")
                    .isEqualTo(before.getExperience());
            assertThat(after.getCoins()).as("a wrong answer moves no coins")
                    .isEqualTo(before.getCoins());
            assertThat(milestoneXpFor(email))
                    .as("a wrong answer must not unlock milestones")
                    .isEqualTo(milestonesBefore);
            assertThat(milestoneCoinsFor(email))
                    .as("a wrong answer must not unlock milestones")
                    .isEqualTo(milestonesCoinsBefore);
        }

        @Test
        @DisplayName("a duplicate submission pays the puzzle bonus exactly once")
        void duplicateSubmissionIsNotPaidTwice() throws Exception {
            String email = "puzzle-replay@example.com";
            String token = signInNewPlayer("puzzle_replay", email);
            setSkillPoints(email, 20);
            unlockSkill(token, skillId("CIPHER_MASTERY"));

            UUID mission = missionId("RECON_PERIMETER");
            startMission(token, "RECON_PERIMETER");
            PuzzleAttempt puzzle = latestPuzzle(email, mission);

            JsonNode first = submitPuzzle(token, mission, puzzle.getPuzzleId(),
                    correctAnswerFor(puzzle));
            assertThat(first.path("rewards").path("experience").asLong())
                    .as("50 + 2% (CIPHER_MASTERY level 1)")
                    .isEqualTo(51);

            PlayerProfile afterFirst = profileOf(email);
            long milestonesAfterFirst = milestoneXpFor(email);

            JsonNode replay = submitPuzzle(token, mission, puzzle.getPuzzleId(),
                    correctAnswerFor(puzzle));

            assertThat(replay.path("alreadySolved").asBoolean()).isTrue();
            assertThat(replay.path("rewards").path("experience").asLong()).isZero();
            assertThat(replay.path("rewards").path("coins").asLong()).isZero();

            PlayerProfile afterReplay = profileOf(email);
            assertThat(afterReplay.getExperience()).as("a replay must move nothing")
                    .isEqualTo(afterFirst.getExperience());
            assertThat(afterReplay.getCoins()).as("a replay must move nothing")
                    .isEqualTo(afterFirst.getCoins());
            assertThat(milestoneXpFor(email))
                    .as("a replay must not re-evaluate milestones")
                    .isEqualTo(milestonesAfterFirst);
        }
    }
}
