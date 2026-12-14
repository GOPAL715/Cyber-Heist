package com.cyberheist.achievement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.boss.BossEncounter;
import com.cyberheist.boss.BossEncounterRepository;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleType;
import tools.jackson.databind.JsonNode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The achievement gallery and the milestones behind it.
 *
 * <p>The themes are the ones the design is built around: the catalogue is
 * server-owned, progress is derived from real play rather than accumulated, an
 * earned milestone is paid exactly once, and one player can never observe another's
 * progress. Reading the gallery is also an evaluation, so a milestone reached
 * offline is credited on the next read rather than being lost.
 */
class AchievementIntegrationTest extends IntegrationTestSupport {

    private static final String CATALOGUE = "/api/v1/player/achievements";

    @Autowired
    private BossEncounterRepository bossEncounterRepository;

    @Test
    @DisplayName("a fresh player sees the whole catalogue, locked and at zero")
    void servesWholeCatalogue() throws Exception {
        String token = signInNewPlayer("ach_first", "ach_first@example.com");

        JsonNode catalogue = getData(token, CATALOGUE);

        assertThat(catalogue).hasSize((int) achievementRepository.count());

        JsonNode firstSteps = find(catalogue, "FIRST_STEPS");
        assertThat(firstSteps.path("unlocked").asBoolean()).isFalse();
        assertThat(firstSteps.path("progress").asLong()).isZero();
        assertThat(firstSteps.path("requirement").asInt()).isEqualTo(1);
        assertThat(firstSteps.path("percentComplete").asInt()).isZero();
        assertThat(firstSteps.path("category").asText()).isEqualTo("MISSIONS");
        assertThat(firstSteps.path("requirementType").asText()).isEqualTo("MISSIONS_COMPLETED");
        // The reward shown is the catalogue's, applied to nothing yet.
        assertThat(firstSteps.path("reward").path("experience").asLong()).isEqualTo(50);
        assertThat(firstSteps.path("reward").path("coins").asLong()).isEqualTo(25);
    }

    @Test
    @DisplayName("solving a mission unlocks the mission milestone and pays exactly once")
    void unlocksAndPaysOnce() throws Exception {
        String email = "ach_mission@example.com";
        String token = signInNewPlayer("ach_mission", email);

        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);

        assertThat(find(getData(token, CATALOGUE), "FIRST_STEPS").path("unlocked").asBoolean())
                .as("completing a mission should earn the first-mission milestone")
                .isTrue();

        PlayerProfile settled = profileOf(email);
        long coins = settled.getCoins();
        long xp = settled.getExperience();

        // A second read re-measures the same facts, finds the milestone already
        // earned, and pays nothing further.
        JsonNode again = getData(token, CATALOGUE);
        assertThat(find(again, "FIRST_STEPS").path("unlocked").asBoolean()).isTrue();
        assertThat(profileOf(email).getCoins()).isEqualTo(coins);
        assertThat(profileOf(email).getExperience()).isEqualTo(xp);

        // Exactly one row carries the unlock, and it has a timestamp.
        UUID userId = userIdOf(email);
        UUID achievementId = achievementRepository.findByCodeAndActiveTrue("FIRST_STEPS")
                .orElseThrow().getId();
        PlayerAchievement row = playerAchievementRepository
                .findByUserIdAndAchievementId(userId, achievementId)
                .orElseThrow();
        assertThat(row.isUnlocked()).isTrue();
        assertThat(row.getUnlockedAt()).isNotNull();
    }

    @Test
    @DisplayName("a milestone already satisfied is credited on the next read, not missed")
    void creditsRetroactively() throws Exception {
        String email = "ach_retro@example.com";
        String token = signInNewPlayer("ach_retro", email);

        // Levelling through the real progression path changes the profile but does
        // not, by itself, evaluate the catalogue.
        applyExperience(email, levelCurve.xpRequiredFor(5));
        assertThat(profileOf(email).getLevel()).isGreaterThanOrEqualTo(5);

        // The read is what credits the level milestone; nothing had to replay the
        // action that crossed the threshold.
        assertThat(find(getData(token, CATALOGUE), "RISING_HACKER").path("unlocked").asBoolean())
                .isTrue();
    }

    @Test
    @DisplayName("detail and recent report earned milestones; an unknown code is a 404")
    void detailRecentAndUnknown() throws Exception {
        String email = "ach_detail@example.com";
        String token = signInNewPlayer("ach_detail", email);
        completeMissionThroughPuzzle(token, "RECON_PERIMETER", email);

        JsonNode recent = getData(token, CATALOGUE + "/recent");
        assertThat(recent).isNotEmpty();
        assertThat(recent).anySatisfy(node ->
                assertThat(node.path("code").asText()).isEqualTo("FIRST_STEPS"));

        JsonNode detail = getData(token, CATALOGUE + "/FIRST_STEPS");
        assertThat(detail.path("code").asText()).isEqualTo("FIRST_STEPS");
        assertThat(detail.path("unlocked").asBoolean()).isTrue();

        mockMvc.perform(authGet(CATALOGUE + "/NOT_A_CODE", token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("the catalogue needs a token and never leaks another player's state")
    void requiresTokenAndIsolatesPlayers() throws Exception {
        mockMvc.perform(get(CATALOGUE)).andExpect(status().isUnauthorized());

        String ownerEmail = "ach_owner_a@example.com";
        String ownerToken = signInNewPlayer("ach_owner_a", ownerEmail);
        completeMissionThroughPuzzle(ownerToken, "RECON_PERIMETER", ownerEmail);

        // A second account has done nothing, and must see its own empty state rather
        // than the first account's unlock.
        String otherToken = signInNewPlayer("ach_owner_b", "ach_owner_b@example.com");

        assertThat(find(getData(otherToken, CATALOGUE), "FIRST_STEPS").path("unlocked").asBoolean())
                .isFalse();
    }

    @Test
    @DisplayName("the capstone counts distinct bosses: repeats do not advance it, the ninth boss unlocks it")
    void capstoneCountsDistinctBosses() throws Exception {
        String email = "ach_capstone@example.com";
        String token = signInNewPlayer("ach_capstone", email);
        UUID userId = userIdOf(email);

        List<UUID> bossIds = bossRepository.findAll().stream()
                .sorted(Comparator.comparingInt(com.cyberheist.boss.Boss::getRequiredLevel)
                        .thenComparing(com.cyberheist.boss.Boss::getCode))
                .map(com.cyberheist.boss.Boss::getId)
                .toList();
        assertThat(bossIds).hasSize(69);

        // Eight distinct victories, then two repeats of the first boss:
        // ten victory rows, still eight distinct bosses.
        for (int i = 0; i < 8; i++) {
            seedVictory(userId, bossIds.get(i));
        }
        seedVictory(userId, bossIds.get(0));
        seedVictory(userId, bossIds.get(0));

        JsonNode before = find(getData(token, CATALOGUE), "LADDER_COMPLETE");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(8);
        assertThat(before.path("requirement").asInt()).isEqualTo(9);
        assertThat(before.path("requirementType").asText()).isEqualTo("DISTINCT_BOSSES_DEFEATED");

        // The ninth distinct boss completes the ladder - and grants its title.
        seedVictory(userId, bossIds.get(8));
        assertThat(find(getData(token, CATALOGUE), "LADDER_COMPLETE").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean ladderOwned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("LADDER_COMPLETE".equals(title.path("code").asText())) {
                ladderOwned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Ladder Lord");
            }
        }
        assertThat(ladderOwned).isTrue();
    }

    @Test
    @DisplayName("prestige capstones unlock at tier 3 for missions and bosses, with their titles")
    void prestigeCapstones() throws Exception {
        String email = "ach_prestige_cap@example.com";
        String token = signInNewPlayer("ach_prestige_cap", email);
        UUID userId = userIdOf(email);

        // Mission at tier 2: halfway up the ladder, still locked.
        com.cyberheist.mission.MissionProgress progress = new com.cyberheist.mission.MissionProgress(
                UUID.randomUUID(), userId, missionId("RECON_PERIMETER"));
        progress.start(Instant.now());
        progress.complete(Instant.now());
        progress.recordPrestigeCompletion(2);
        progressRepository.saveAndFlush(progress);

        JsonNode before = getData(token, CATALOGUE);
        assertThat(find(before, "PRESTIGE_MASTER").path("unlocked").asBoolean()).isFalse();
        assertThat(find(before, "PRESTIGE_MASTER").path("progress").asLong()).isEqualTo(2);
        assertThat(find(before, "TRIPLE_PRESTIGE").path("progress").asLong()).isZero();

        // Tier 3 on both ladders unlocks both capstones and their titles.
        progress.recordPrestigeCompletion(3);
        progressRepository.saveAndFlush(progress);
        seedVictoryAtTier(userId, bossId("THE_FIREWALL"), 3);

        JsonNode after = getData(token, CATALOGUE);
        assertThat(find(after, "PRESTIGE_MASTER").path("unlocked").asBoolean()).isTrue();
        assertThat(find(after, "TRIPLE_PRESTIGE").path("unlocked").asBoolean()).isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        java.util.Map<String, JsonNode> titlesByCode = new java.util.HashMap<>();
        for (JsonNode title : flair.path("titles")) {
            titlesByCode.put(title.path("code").asText(), title);
        }
        assertThat(titlesByCode.get("PRESTIGE_MASTER").path("owned").asBoolean()).isTrue();
        assertThat(titlesByCode.get("PRESTIGE_MASTER").path("name").asText()).isEqualTo("Prestige Master");
        assertThat(titlesByCode.get("TRIPLE_PRESTIGE").path("owned").asBoolean()).isTrue();
        assertThat(titlesByCode.get("TRIPLE_PRESTIGE").path("name").asText()).isEqualTo("Triple Crown");
    }

    @Test
    @DisplayName("ultra-capstones need the whole catalogue at tier 3: missions counted, bosses distinct")
    void ultraCapstones() throws Exception {
        String email = "ach_ultra@example.com";
        String token = signInNewPlayer("ach_ultra", email);
        UUID userId = userIdOf(email);

        // 24 of 25 missions at tier 3: locked at 24/25.
        List<UUID> missionIds = missionRepository.findAll().stream()
                .sorted(Comparator.comparingInt(com.cyberheist.mission.Mission::getRequiredLevel)
                        .thenComparing(com.cyberheist.mission.Mission::getCode))
                .map(com.cyberheist.mission.Mission::getId)
                .toList();
        assertThat(missionIds).hasSize(85);
        for (int i = 0; i < 24; i++) {
            var progress = new com.cyberheist.mission.MissionProgress(
                    UUID.randomUUID(), userId, missionIds.get(i));
            progress.start(Instant.now());
            progress.complete(Instant.now());
            progress.recordPrestigeCompletion(3);
            progressRepository.saveAndFlush(progress);
        }
        JsonNode before = find(getData(token, CATALOGUE), "GRAND_TOUR");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(24);
        assertThat(before.path("requirement").asInt()).isEqualTo(25);

        // The 25th mission at tier 3 completes the grand tour.
        var last = new com.cyberheist.mission.MissionProgress(
                UUID.randomUUID(), userId, missionIds.get(24));
        last.start(Instant.now());
        last.complete(Instant.now());
        last.recordPrestigeCompletion(3);
        progressRepository.saveAndFlush(last);
        assertThat(find(getData(token, CATALOGUE), "GRAND_TOUR").path("unlocked").asBoolean()).isTrue();

        // Bosses: 8 distinct at tier 3 plus a repeat stays locked at 8/9.
        List<UUID> bossIds = bossRepository.findAll().stream()
                .sorted(Comparator.comparingInt(com.cyberheist.boss.Boss::getRequiredLevel)
                        .thenComparing(com.cyberheist.boss.Boss::getCode))
                .map(com.cyberheist.boss.Boss::getId)
                .toList();
        for (int i = 0; i < 8; i++) {
            seedVictoryAtTier(userId, bossIds.get(i), 3);
        }
        seedVictoryAtTier(userId, bossIds.get(0), 3);
        JsonNode bossBefore = find(getData(token, CATALOGUE), "PRESTIGE_CONQUEROR");
        assertThat(bossBefore.path("unlocked").asBoolean()).isFalse();
        assertThat(bossBefore.path("progress").asLong()).isEqualTo(8);

        seedVictoryAtTier(userId, bossIds.get(8), 3);
        assertThat(find(getData(token, CATALOGUE), "PRESTIGE_CONQUEROR").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        java.util.Map<String, JsonNode> titlesByCode = new java.util.HashMap<>();
        for (JsonNode title : flair.path("titles")) {
            titlesByCode.put(title.path("code").asText(), title);
        }
        assertThat(titlesByCode.get("GRAND_TOUR").path("owned").asBoolean()).isTrue();
        assertThat(titlesByCode.get("GRAND_TOUR").path("name").asText()).isEqualTo("Grand Tourer");
        assertThat(titlesByCode.get("PRESTIGE_CONQUEROR").path("owned").asBoolean()).isTrue();
        assertThat(titlesByCode.get("PRESTIGE_CONQUEROR").path("name").asText())
                .isEqualTo("Prestige Conqueror");
    }

    @Test
    @DisplayName("memory solves accumulate to Perfect Recall at ten, granting Memory Palace")
    void memorySolvedCapstone() throws Exception {
        String email = "ach_memory@example.com";
        String token = signInNewPlayer("ach_memory", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("RECALL_PROTOCOL");

        for (int i = 1; i <= 9; i++) {
            seedSolvedMemoryAttempt(userId, missionId, i);
        }
        JsonNode before = find(getData(token, CATALOGUE), "MEMORY_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);
        assertThat(before.path("requirement").asInt()).isEqualTo(10);

        seedSolvedMemoryAttempt(userId, missionId, 10);
        assertThat(find(getData(token, CATALOGUE), "MEMORY_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("MEMORY_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Memory Palace");
            }
        }
        assertThat(owned).isTrue();
    }

    private void seedSolvedMemoryAttempt(UUID userId, UUID missionId, int attemptNumber) {
        Instant now = Instant.now();
        PuzzleAttempt attempt = new PuzzleAttempt(
                UUID.randomUUID(), userId, missionId, UUID.randomUUID(),
                PuzzleType.MEMORY, MissionDifficulty.MEDIUM, 4242L + attemptNumber,
                now, now.plus(Duration.ofMinutes(5)), attemptNumber);
        attempt.submit(PuzzleAttemptStatus.SUCCEEDED, now);
        puzzleRepository.saveAndFlush(attempt);
    }

    @Test
    @DisplayName("binary solves accumulate to Bitwise at ten, granting its title")
    void binarySolvedCapstone() throws Exception {
        String email = "ach_binary@example.com";
        String token = signInNewPlayer("ach_binary", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("BIT_SHIFT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.BINARY);
        }
        JsonNode before = find(getData(token, CATALOGUE), "BINARY_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.BINARY);
        assertThat(find(getData(token, CATALOGUE), "BINARY_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("BINARY_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Bitwise");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("coordinate solves accumulate to Pathfinder at ten, granting its title")
    void coordsSolvedCapstone() throws Exception {
        String email = "ach_coords@example.com";
        String token = signInNewPlayer("ach_coords", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("VECTOR_DRIFT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.COORDS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "COORDS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.COORDS);
        assertThat(find(getData(token, CATALOGUE), "COORDS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("COORDS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Pathfinder");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("grid solves accumulate to Trailblazer at ten, granting its title")
    void gridSolvedCapstone() throws Exception {
        String email = "ach_grid@example.com";
        String token = signInNewPlayer("ach_grid", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("SHORTEST_PATH");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.GRID);
        }
        JsonNode before = find(getData(token, CATALOGUE), "GRID_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.GRID);
        assertThat(find(getData(token, CATALOGUE), "GRID_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("GRID_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Trailblazer");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("roman solves accumulate to Senator at ten, granting its title")
    void romanSolvedCapstone() throws Exception {
        String email = "ach_roman@example.com";
        String token = signInNewPlayer("ach_roman", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("IMPERIAL_NUMERALS");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.ROMAN);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ROMAN_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.ROMAN);
        assertThat(find(getData(token, CATALOGUE), "ROMAN_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ROMAN_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Senator");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("clock solves accumulate to Timekeeper at ten, granting its title")
    void clockSolvedCapstone() throws Exception {
        String email = "ach_clock@example.com";
        String token = signInNewPlayer("ach_clock", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COUNTDOWN");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.CLOCK);
        }
        JsonNode before = find(getData(token, CATALOGUE), "CLOCK_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.CLOCK);
        assertThat(find(getData(token, CATALOGUE), "CLOCK_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("CLOCK_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Timekeeper");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("equation solves accumulate to Algebraist at ten, granting its title")
    void equationSolvedCapstone() throws Exception {
        String email = "ach_equation@example.com";
        String token = signInNewPlayer("ach_eq", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("EQUILIBRIUM");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.EQUATION);
        }
        JsonNode before = find(getData(token, CATALOGUE), "EQUATION_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.EQUATION);
        assertThat(find(getData(token, CATALOGUE), "EQUATION_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("EQUATION_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Algebraist");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("fraction solves accumulate to Numerator at ten, granting its title")
    void fractionSolvedCapstone() throws Exception {
        String email = "ach_fraction@example.com";
        String token = signInNewPlayer("ach_frac", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COMMON_DENOMINATOR");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.FRACTION);
        }
        JsonNode before = find(getData(token, CATALOGUE), "FRACTION_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.FRACTION);
        assertThat(find(getData(token, CATALOGUE), "FRACTION_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("FRACTION_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Numerator");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("prime solves accumulate to Prime at ten, granting its title")
    void primeSolvedCapstone() throws Exception {
        String email = "ach_prime@example.com";
        String token = signInNewPlayer("ach_prime", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("PRIME_TIME");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.PRIME);
        }
        JsonNode before = find(getData(token, CATALOGUE), "PRIME_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.PRIME);
        assertThat(find(getData(token, CATALOGUE), "PRIME_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PRIME_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Prime");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("percentage solves accumulate to Discounter at ten, granting its title")
    void percentageSolvedCapstone() throws Exception {
        String email = "ach_percentage@example.com";
        String token = signInNewPlayer("ach_pct", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("DISCOUNT_CODE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.PERCENTAGE);
        }
        JsonNode before = find(getData(token, CATALOGUE), "PERCENTAGE_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.PERCENTAGE);
        assertThat(find(getData(token, CATALOGUE), "PERCENTAGE_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PERCENTAGE_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Discounter");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("gcdlcm solves accumulate to Common Ground at ten, granting its title")
    void gcdlcmSolvedCapstone() throws Exception {
        String email = "ach_gcdlcm@example.com";
        String token = signInNewPlayer("ach_gcd", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COMMON_MULTIPLE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.GCDLCM);
        }
        JsonNode before = find(getData(token, CATALOGUE), "GCDLCM_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.GCDLCM);
        assertThat(find(getData(token, CATALOGUE), "GCDLCM_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("GCDLCM_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Common Ground");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("temperature solves accumulate to Forecaster at ten, granting its title")
    void temperatureSolvedCapstone() throws Exception {
        String email = "ach_temperature@example.com";
        String token = signInNewPlayer("ach_temp", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("CLIMATE_CONTROL");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.TEMPERATURE);
        }
        JsonNode before = find(getData(token, CATALOGUE), "TEMPERATURE_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.TEMPERATURE);
        assertThat(find(getData(token, CATALOGUE), "TEMPERATURE_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("TEMPERATURE_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Forecaster");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("length solves accumulate to Surveyor at ten, granting its title")
    void lengthSolvedCapstone() throws Exception {
        String email = "ach_length@example.com";
        String token = signInNewPlayer("ach_length", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("MEASURE_UP");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.LENGTH);
        }
        JsonNode before = find(getData(token, CATALOGUE), "LENGTH_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.LENGTH);
        assertThat(find(getData(token, CATALOGUE), "LENGTH_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("LENGTH_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Surveyor");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("weight solves accumulate to Heavyweight at ten, granting its title")
    void weightSolvedCapstone() throws Exception {
        String email = "ach_weight@example.com";
        String token = signInNewPlayer("ach_weight", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("OVERWEIGHT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.WEIGHT);
        }
        JsonNode before = find(getData(token, CATALOGUE), "WEIGHT_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.WEIGHT);
        assertThat(find(getData(token, CATALOGUE), "WEIGHT_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("WEIGHT_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Heavyweight");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("power solves accumulate to Exponential at ten, granting its title")
    void powersSolvedCapstone() throws Exception {
        String email = "ach_powers@example.com";
        String token = signInNewPlayer("ach_powers", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COMPOUND_INTEREST");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.POWERS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "POWERS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.POWERS);
        assertThat(find(getData(token, CATALOGUE), "POWERS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("POWERS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Exponential");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("speed solves accumulate to Velocity at ten, granting its title")
    void speedSolvedCapstone() throws Exception {
        String email = "ach_speed@example.com";
        String token = signInNewPlayer("ach_speed", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("SPEED_LIMIT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.SPEED);
        }
        JsonNode before = find(getData(token, CATALOGUE), "SPEED_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.SPEED);
        assertThat(find(getData(token, CATALOGUE), "SPEED_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("SPEED_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Velocity");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("combinatorics solves accumulate to Combinatorialist at ten, granting its title")
    void combinatoricsSolvedCapstone() throws Exception {
        String email = "ach_combinatorics@example.com";
        String token = signInNewPlayer("ach_comb", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COMBINATION_LOCK");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.COMBINATORICS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "COMBINATORICS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.COMBINATORICS);
        assertThat(find(getData(token, CATALOGUE), "COMBINATORICS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("COMBINATORICS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Combinatorialist");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("area solves accumulate to Geometer at ten, granting its title")
    void areaSolvedCapstone() throws Exception {
        String email = "ach_area@example.com";
        String token = signInNewPlayer("ach_area", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("FLOOR_PLAN");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.AREA);
        }
        JsonNode before = find(getData(token, CATALOGUE), "AREA_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.AREA);
        assertThat(find(getData(token, CATALOGUE), "AREA_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("AREA_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Geometer");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("volume solves accumulate to Gauger at ten, granting its title")
    void volumeSolvedCapstone() throws Exception {
        String email = "ach_volume@example.com";
        String token = signInNewPlayer("ach_volume", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("FULL_TANK");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.VOLUME);
        }
        JsonNode before = find(getData(token, CATALOGUE), "VOLUME_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.VOLUME);
        assertThat(find(getData(token, CATALOGUE), "VOLUME_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("VOLUME_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Gauger");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("duration solves accumulate to Chronologist at ten, granting its title")
    void durationSolvedCapstone() throws Exception {
        String email = "ach_duration@example.com";
        String token = signInNewPlayer("ach_duration", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("OVERTIME");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.DURATION);
        }
        JsonNode before = find(getData(token, CATALOGUE), "DURATION_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.DURATION);
        assertThat(find(getData(token, CATALOGUE), "DURATION_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("DURATION_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Chronologist");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("rounding solves accumulate to Estimator at ten, granting its title")
    void roundingSolvedCapstone() throws Exception {
        String email = "ach_rounding@example.com";
        String token = signInNewPlayer("ach_round", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("ROUGH_ESTIMATE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.ROUNDING);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ROUNDING_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.ROUNDING);
        assertThat(find(getData(token, CATALOGUE), "ROUNDING_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ROUNDING_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Estimator");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("root solves accumulate to Radical at ten, granting its title")
    void rootsSolvedCapstone() throws Exception {
        String email = "ach_roots@example.com";
        String token = signInNewPlayer("ach_roots", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("TAKE_ROOT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.ROOTS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ROOTS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.ROOTS);
        assertThat(find(getData(token, CATALOGUE), "ROOTS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ROOTS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Radical");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("logarithm solves accumulate to Decibel at ten, granting its title")
    void logarithmsSolvedCapstone() throws Exception {
        String email = "ach_logarithms@example.com";
        String token = signInNewPlayer("ach_log", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("LOG_SCALE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.LOGARITHMS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "LOGARITHMS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.LOGARITHMS);
        assertThat(find(getData(token, CATALOGUE), "LOGARITHMS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("LOGARITHMS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Decibel");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("statistics solves accumulate to Statistician at ten, granting its title")
    void statisticsSolvedCapstone() throws Exception {
        String email = "ach_statistics@example.com";
        String token = signInNewPlayer("ach_stats", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("MEAN_VALUE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.STATISTICS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "STATISTICS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.STATISTICS);
        assertThat(find(getData(token, CATALOGUE), "STATISTICS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("STATISTICS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Statistician");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("factorial solves accumulate to Factorial at ten, granting its title")
    void factorialSolvedCapstone() throws Exception {
        String email = "ach_factorial@example.com";
        String token = signInNewPlayer("ach_fact", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("BIG_FACTORIAL");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.FACTORIAL);
        }
        JsonNode before = find(getData(token, CATALOGUE), "FACTORIAL_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.FACTORIAL);
        assertThat(find(getData(token, CATALOGUE), "FACTORIAL_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("FACTORIAL_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Factorial");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("angle solves accumulate to Cartographer at ten, granting its title")
    void anglesSolvedCapstone() throws Exception {
        String email = "ach_angles@example.com";
        String token = signInNewPlayer("ach_angles", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("FULL_CIRCLE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.ANGLES);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ANGLES_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.ANGLES);
        assertThat(find(getData(token, CATALOGUE), "ANGLES_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ANGLES_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Cartographer");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("a1z26 solves accumulate to Decoder at ten, granting its title")
    void a1z26SolvedCapstone() throws Exception {
        String email = "ach_a1z26@example.com";
        String token = signInNewPlayer("ach_a1z26", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("LETTER_LEDGER");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.A1Z26);
        }
        JsonNode before = find(getData(token, CATALOGUE), "A1Z26_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.A1Z26);
        assertThat(find(getData(token, CATALOGUE), "A1Z26_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("A1Z26_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Decoder");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("zone solves accumulate to Globetrotter at ten, granting its title")
    void zoneSolvedCapstone() throws Exception {
        String email = "ach_zone@example.com";
        String token = signInNewPlayer("ach_zone", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("JET_LAG");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.ZONE);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ZONE_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.ZONE);
        assertThat(find(getData(token, CATALOGUE), "ZONE_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ZONE_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Globetrotter");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("function solves accumulate to Evaluator at ten, granting its title")
    void functionsSolvedCapstone() throws Exception {
        String email = "ach_functions@example.com";
        String token = signInNewPlayer("ach_func", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("FUNCTION_CALL");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.FUNCTIONS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "FUNCTIONS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.FUNCTIONS);
        assertThat(find(getData(token, CATALOGUE), "FUNCTIONS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("FUNCTIONS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Evaluator");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("distance solves accumulate to Measurer at ten, granting its title")
    void distanceSolvedCapstone() throws Exception {
        String email = "ach_distance@example.com";
        String token = signInNewPlayer("ach_dist", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("CROSSING");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.DISTANCE);
        }
        JsonNode before = find(getData(token, CATALOGUE), "DISTANCE_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.DISTANCE);
        assertThat(find(getData(token, CATALOGUE), "DISTANCE_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("DISTANCE_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Measurer");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("one solve in every family unlocks Every Family, granting its title")
    void allFamiliesCapstone() throws Exception {
        String email = "ach_allfamilies@example.com";
        String token = signInNewPlayer("ach_allfam", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("CROSSING");
        PuzzleType[] families = PuzzleType.values();

        // The threshold is fixed at issuance (37 at Phase 73); families added
        // since do not raise it, so drive the seeding off the catalogue value.
        JsonNode catalogueEntry = find(getData(token, CATALOGUE), "ALL_FAMILIES");
        int required = catalogueEntry.path("requirement").asInt();
        int attempt = 1;
        for (int i = 0; i < required - 1; i++) {
            seedSolvedAttempt(userId, missionId, attempt++, families[i]);
        }
        JsonNode before = find(getData(token, CATALOGUE), "ALL_FAMILIES");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(required - 1);
        assertThat(before.path("requirement").asLong()).isEqualTo(required);

        seedSolvedAttempt(userId, missionId, attempt, families[required - 1]);
        assertThat(find(getData(token, CATALOGUE), "ALL_FAMILIES").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ALL_FAMILIES".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Completionist");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("probability solves accumulate to Bookmaker at ten, granting its title")
    void probabilitySolvedCapstone() throws Exception {
        String email = "ach_probability@example.com";
        String token = signInNewPlayer("ach_prob", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("ODDS_ON");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.PROBABILITY);
        }
        JsonNode before = find(getData(token, CATALOGUE), "PROBABILITY_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.PROBABILITY);
        assertThat(find(getData(token, CATALOGUE), "PROBABILITY_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("PROBABILITY_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Bookmaker");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("vieta solves accumulate to Symmetric at ten, granting its title")
    void vietaSolvedCapstone() throws Exception {
        String email = "ach_vieta@example.com";
        String token = signInNewPlayer("ach_vieta", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("ROOT_SUM");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.VIETA);
        }
        JsonNode before = find(getData(token, CATALOGUE), "VIETA_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.VIETA);
        assertThat(find(getData(token, CATALOGUE), "VIETA_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("VIETA_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Symmetric");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("hex solves accumulate to Hexadecimal at ten, granting its title")
    void hexSolvedCapstone() throws Exception {
        String email = "ach_hex@example.com";
        String token = signInNewPlayer("ach_hex", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("HEX_DECODE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.HEX);
        }
        JsonNode before = find(getData(token, CATALOGUE), "HEX_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.HEX);
        assertThat(find(getData(token, CATALOGUE), "HEX_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("HEX_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Hexadecimal");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("fibonacci solves accumulate to Spiral at ten, granting its title")
    void fibonacciSolvedCapstone() throws Exception {
        String email = "ach_fibonacci@example.com";
        String token = signInNewPlayer("ach_fib", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("GOLDEN_SPIRAL");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.FIBONACCI);
        }
        JsonNode before = find(getData(token, CATALOGUE), "FIBONACCI_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.FIBONACCI);
        assertThat(find(getData(token, CATALOGUE), "FIBONACCI_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("FIBONACCI_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Spiral");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("slope solves accumulate to Gradient at ten, granting its title")
    void slopeSolvedCapstone() throws Exception {
        String email = "ach_slope@example.com";
        String token = signInNewPlayer("ach_slope", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("STEEP_CLIMB");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.SLOPE);
        }
        JsonNode before = find(getData(token, CATALOGUE), "SLOPE_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.SLOPE);
        assertThat(find(getData(token, CATALOGUE), "SLOPE_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("SLOPE_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Gradient");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("matrix solves accumulate to Invertible at ten, granting its title")
    void matrixSolvedCapstone() throws Exception {
        String email = "ach_matrix@example.com";
        String token = signInNewPlayer("ach_matrix", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("LATTICE_RUN");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.MATRIX);
        }
        JsonNode before = find(getData(token, CATALOGUE), "MATRIX_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.MATRIX);
        assertThat(find(getData(token, CATALOGUE), "MATRIX_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("MATRIX_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Invertible");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("complex solves accumulate to Imaginary at ten, granting its title")
    void complexSolvedCapstone() throws Exception {
        String email = "ach_complex@example.com";
        String token = signInNewPlayer("ach_complex", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("IMAGINARY_RUN");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.COMPLEX);
        }
        JsonNode before = find(getData(token, CATALOGUE), "COMPLEX_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.COMPLEX);
        assertThat(find(getData(token, CATALOGUE), "COMPLEX_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("COMPLEX_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Imaginary");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("vector solves accumulate to Resultant at ten, granting its title")
    void vectorSolvedCapstone() throws Exception {
        String email = "ach_vector@example.com";
        String token = signInNewPlayer("ach_vector", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("THRUST_VECTOR");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.VECTORS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "VECTORS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.VECTORS);
        assertThat(find(getData(token, CATALOGUE), "VECTORS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("VECTORS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Resultant");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("sets solves accumulate to Intersection at ten, granting its title")
    void setsSolvedCapstone() throws Exception {
        String email = "ach_sets@example.com";
        String token = signInNewPlayer("ach_sets", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("COMMON_GROUND");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.SETS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "SETS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.SETS);
        assertThat(find(getData(token, CATALOGUE), "SETS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("SETS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Intersection");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("work solves accumulate to Workhorse at ten, granting its title")
    void workSolvedCapstone() throws Exception {
        String email = "ach_work@example.com";
        String token = signInNewPlayer("ach_work", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("DOUBLE_SHIFT");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.WORK);
        }
        JsonNode before = find(getData(token, CATALOGUE), "WORK_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.WORK);
        assertThat(find(getData(token, CATALOGUE), "WORK_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("WORK_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Workhorse");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("ratio solves accumulate to Proportional at ten, granting its title")
    void ratioSolvedCapstone() throws Exception {
        String email = "ach_ratio@example.com";
        String token = signInNewPlayer("ach_ratio", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("FAIR_SHARE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.RATIOS);
        }
        JsonNode before = find(getData(token, CATALOGUE), "RATIOS_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.RATIOS);
        assertThat(find(getData(token, CATALOGUE), "RATIOS_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("RATIOS_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Proportional");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("interest solves accumulate to Creditor at ten, granting its title")
    void interestSolvedCapstone() throws Exception {
        String email = "ach_interest@example.com";
        String token = signInNewPlayer("ach_interest", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("SILVER_LOAN");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.INTEREST);
        }
        JsonNode before = find(getData(token, CATALOGUE), "INTEREST_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.INTEREST);
        assertThat(find(getData(token, CATALOGUE), "INTEREST_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("INTEREST_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Creditor");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("graph solves accumulate to Connected at ten, granting its title")
    void graphSolvedCapstone() throws Exception {
        String email = "ach_graph@example.com";
        String token = signInNewPlayer("ach_graph", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("NODE_LINKS");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.GRAPH);
        }
        JsonNode before = find(getData(token, CATALOGUE), "GRAPH_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.GRAPH);
        assertThat(find(getData(token, CATALOGUE), "GRAPH_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("GRAPH_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Connected");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("inequality solves accumulate to Threshold at ten, granting its title")
    void inequalitySolvedCapstone() throws Exception {
        String email = "ach_inequality@example.com";
        String token = signInNewPlayer("ach_inequality", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("BOUNDARY_LINE");

        for (int i = 1; i <= 9; i++) {
            seedSolvedAttempt(userId, missionId, i, PuzzleType.INEQUALITIES);
        }
        JsonNode before = find(getData(token, CATALOGUE), "INEQUALITIES_SOLVED");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(9);

        seedSolvedAttempt(userId, missionId, 10, PuzzleType.INEQUALITIES);
        assertThat(find(getData(token, CATALOGUE), "INEQUALITIES_SOLVED").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("INEQUALITIES_SOLVED".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Threshold");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("the thousandth solved puzzle unlocks Marathon, granting its title")
    void marathonCapstone() throws Exception {
        String email = "ach_marathon@example.com";
        String token = signInNewPlayer("ach_marathon", email);
        UUID userId = userIdOf(email);
        UUID missionId = missionId("VAULT_TOUR");

        Instant now = Instant.now();
        List<com.cyberheist.puzzle.PuzzleAttempt> attempts = new ArrayList<>();
        for (int i = 1; i <= 999; i++) {
            PuzzleAttempt attempt = new PuzzleAttempt(
                    UUID.randomUUID(), userId, missionId, UUID.randomUUID(),
                    PuzzleType.CIPHER, MissionDifficulty.MEDIUM, 9000L + i,
                    now, now.plus(Duration.ofMinutes(5)), i);
            attempt.submit(PuzzleAttemptStatus.SUCCEEDED, now);
            attempts.add(attempt);
        }
        puzzleRepository.saveAllAndFlush(attempts);

        JsonNode before = find(getData(token, CATALOGUE), "MARATHON");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(999);
        assertThat(before.path("requirement").asLong()).isEqualTo(1000);

        seedSolvedAttempt(userId, missionId, 1000, PuzzleType.CIPHER);
        assertThat(find(getData(token, CATALOGUE), "MARATHON").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("MARATHON".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Marathoner");
            }
        }
        assertThat(owned).isTrue();
    }

    private void seedSolvedAttempt(UUID userId, UUID missionId, int attemptNumber, PuzzleType type) {
        Instant now = Instant.now();
        PuzzleAttempt attempt = new PuzzleAttempt(
                UUID.randomUUID(), userId, missionId, UUID.randomUUID(),
                type, MissionDifficulty.MEDIUM, 9000L + attemptNumber,
                now, now.plus(Duration.ofMinutes(5)), attemptNumber);
        attempt.submit(PuzzleAttemptStatus.SUCCEEDED, now);
        puzzleRepository.saveAndFlush(attempt);
    }

    private void seedVictoryAtTier(UUID userId, UUID bossId, int prestigeLevel) {
        BossEncounter encounter = new BossEncounter(
                UUID.randomUUID(), userId, bossId, 3, Instant.now(), Duration.ofMinutes(60), prestigeLevel);
        encounter.win(100, 50, Instant.now());
        bossEncounterRepository.saveAndFlush(encounter);
    }

    @Test
    @DisplayName("victories over every boss unlock Every Boss, granting its title")
    void allBossesCapstone() throws Exception {
        String email = "ach_allbosses@example.com";
        String token = signInNewPlayer("ach_allboss", email);
        UUID userId = userIdOf(email);

        List<UUID> bossIds = bossRepository.findAll().stream()
                .sorted(Comparator.comparingInt(com.cyberheist.boss.Boss::getRequiredLevel)
                        .thenComparing(com.cyberheist.boss.Boss::getCode))
                .map(com.cyberheist.boss.Boss::getId)
                .toList();

        // The threshold is fixed at issuance (44 at Phase 78); bosses added
        // since do not raise it, so drive the seeding off the catalogue value.
        int required = find(getData(token, CATALOGUE), "ALL_BOSSES").path("requirement").asInt();
        for (int i = 0; i < required - 1; i++) {
            seedVictory(userId, bossIds.get(i));
        }
        JsonNode before = find(getData(token, CATALOGUE), "ALL_BOSSES");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(required - 1);
        assertThat(before.path("requirement").asLong()).isEqualTo(required);

        seedVictory(userId, bossIds.get(required - 1));
        assertThat(find(getData(token, CATALOGUE), "ALL_BOSSES").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("ALL_BOSSES".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Vanquisher");
            }
        }
        assertThat(owned).isTrue();
    }

    @Test
    @DisplayName("completing the last mission unlocks Every Mission, granting its title")
    void everyMissionCapstone() throws Exception {
        String email = "ach_everymission@example.com";
        String token = signInNewPlayer("ach_everymission", email);
        UUID userId = userIdOf(email);

        List<UUID> missionIds = missionRepository.findAll().stream()
                .sorted(Comparator.comparingInt(com.cyberheist.mission.Mission::getRequiredLevel)
                        .thenComparing(com.cyberheist.mission.Mission::getCode))
                .map(com.cyberheist.mission.Mission::getId)
                .toList();

        // The threshold is fixed at issuance (67 at Phase 89); missions added
        // since do not raise it, so drive the seeding off the catalogue value.
        int required = find(getData(token, CATALOGUE), "EVERY_MISSION").path("requirement").asInt();
        for (int i = 0; i < required - 1; i++) {
            var progress = new com.cyberheist.mission.MissionProgress(
                    UUID.randomUUID(), userId, missionIds.get(i));
            progress.start(Instant.now());
            progress.complete(Instant.now());
            progressRepository.saveAndFlush(progress);
        }
        JsonNode before = find(getData(token, CATALOGUE), "EVERY_MISSION");
        assertThat(before.path("unlocked").asBoolean()).isFalse();
        assertThat(before.path("progress").asLong()).isEqualTo(required - 1);
        assertThat(before.path("requirement").asLong()).isEqualTo(required);

        var last = new com.cyberheist.mission.MissionProgress(
                UUID.randomUUID(), userId, missionIds.get(required - 1));
        last.start(Instant.now());
        last.complete(Instant.now());
        progressRepository.saveAndFlush(last);
        assertThat(find(getData(token, CATALOGUE), "EVERY_MISSION").path("unlocked").asBoolean())
                .isTrue();

        JsonNode flair = getData(token, "/api/v1/player/flair");
        boolean owned = false;
        for (JsonNode title : flair.path("titles")) {
            if ("EVERY_MISSION".equals(title.path("code").asText())) {
                owned = title.path("owned").asBoolean();
                assertThat(title.path("name").asText()).isEqualTo("Finisher");
            }
        }
        assertThat(owned).isTrue();
    }

    private void seedVictory(UUID userId, UUID bossId) {
        BossEncounter encounter = new BossEncounter(
                UUID.randomUUID(), userId, bossId, 3, Instant.now(), Duration.ofMinutes(60));
        // Positive awards: the rewards check constraint requires them on a VICTORY row.
        encounter.win(100, 50, Instant.now());
        bossEncounterRepository.saveAndFlush(encounter);
    }

    private static JsonNode find(JsonNode catalogue, String code) {
        for (JsonNode node : catalogue) {
            if (code.equals(node.path("code").asText())) {
                return node;
            }
        }
        throw new AssertionError("Achievement " + code + " was not in the catalogue");
    }
}
