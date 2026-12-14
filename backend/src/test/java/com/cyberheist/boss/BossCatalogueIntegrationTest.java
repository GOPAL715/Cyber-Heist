package com.cyberheist.boss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import tools.jackson.databind.JsonNode;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Reading the boss catalogue.
 *
 * <p>The board is the entry point to the whole system, so what matters is that
 * it reports the server's own view of what a player can and cannot do.
 */
class BossCatalogueIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("lists every active boss with its server-defined figures")
    void listsActiveBosses() throws Exception {
        String token = signInNewPlayer("boss_list", "boss_list@example.com");

        JsonNode bosses = getData(token, "/api/v1/player/bosses");

        assertThat(bosses).hasSize(69);
        JsonNode firewall = findBoss(bosses, "THE_FIREWALL");
        assertThat(firewall.path("name").asText()).isEqualTo("The Firewall");
        assertThat(firewall.path("difficulty").asText()).isEqualTo("MEDIUM");
        assertThat(firewall.path("requiredLevel").asInt()).isEqualTo(6);
        assertThat(firewall.path("energyCost").asInt()).isEqualTo(30);
        assertThat(firewall.path("stageCount").asInt()).isEqualTo(3);
        assertThat(firewall.path("xpReward").asLong()).isEqualTo(350);
        assertThat(firewall.path("coinReward").asLong()).isEqualTo(220);
    }

    @Test
    @DisplayName("exposes each boss's phases in order")
    void exposesStagesInOrder() throws Exception {
        String token = signInNewPlayer("boss_stages", "boss_stages@example.com");

        JsonNode stages = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FIREWALL").path("stages");

        assertThat(stages).hasSize(3);
        assertThat(stages.get(0).path("stageNumber").asInt()).isEqualTo(1);
        assertThat(stages.get(2).path("stageNumber").asInt()).isEqualTo(3);
        // Every boss draws a different combination of existing puzzle families.
        assertThat(stages.get(0).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(stages.get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(stages.get(2).path("puzzleType").asText()).isEqualTo("LOGIC");
        // Damage sums to the starting integrity, so a boss always falls.
        assertThat(stages.get(0).path("damageValue").asInt()
                + stages.get(1).path("damageValue").asInt()
                + stages.get(2).path("damageValue").asInt()).isEqualTo(100);
    }

    @Test
    @DisplayName("marks a boss above the player's level as locked")
    void marksLockedBosses() throws Exception {
        String token = signInNewPlayer("boss_locked", "boss_locked@example.com");

        JsonNode bosses = getData(token, "/api/v1/player/bosses");

        // A level 1 player can reach nothing.
        for (JsonNode boss : bosses) {
            assertThat(boss.path("availability").asText()).isEqualTo("LOCKED");
            assertThat(boss.path("canStart").asBoolean()).isFalse();
            assertThat(boss.path("blockedReason").asText()).contains("Requires level");
        }
    }

    @Test
    @DisplayName("marks a boss the player has reached as available")
    void marksAvailableBosses() throws Exception {
        String email = "boss_ready@example.com";
        String token = signInNewPlayer("boss_ready", email);
        levelUpTo(email, 6);

        JsonNode firewall = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FIREWALL");
        assertThat(firewall.path("availability").asText()).isEqualTo("AVAILABLE");
        assertThat(firewall.path("canStart").asBoolean()).isTrue();

        // And a higher-tier boss is still locked at the same level.
        assertThat(findBoss(getData(token, "/api/v1/player/bosses"), "THE_ARCHITECT")
                .path("availability").asText()).isEqualTo("LOCKED");
    }

    @Test
    @DisplayName("returns one boss's detail with its phases and cooldowns")
    void returnsBossDetail() throws Exception {
        String email = "boss_detail@example.com";
        String token = signInNewPlayer("boss_detail", email);
        levelUpTo(email, 10);

        mockMvc.perform(authGet("/api/v1/player/bosses/" + bossId("THE_PHANTOM"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.code").value("THE_PHANTOM"))
                .andExpect(jsonPath("$.data.requiredLevel").value(10))
                .andExpect(jsonPath("$.data.energyCost").value(40))
                .andExpect(jsonPath("$.data.cooldownVictoryMinutes").value(720))
                .andExpect(jsonPath("$.data.cooldownDefeatMinutes").value(30))
                .andExpect(jsonPath("$.data.stages.length()").value(3));
    }

    @Test
    @DisplayName("404s a boss that does not exist")
    void unknownBossIsNotFound() throws Exception {
        String token = signInNewPlayer("boss_ghost", "boss_ghost@example.com");

        mockMvc.perform(authGet("/api/v1/player/bosses/" + randomUuid(), token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("hides a retired boss from the catalogue")
    void hidesRetiredBosses() throws Exception {
        String token = signInNewPlayer("boss_retired", "boss_retired@example.com");
        UUID retired = bossId("BLACK_ICE");

        withBossRetired("BLACK_ICE", () -> {
            try {
                assertThat(findBoss(getData(token, "/api/v1/player/bosses"), "BLACK_ICE")).isNull();
                mockMvc.perform(authGet("/api/v1/player/bosses/" + retired, token))
                        .andExpect(status().isNotFound());
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    @Test
    @DisplayName("requires authentication for every boss route")
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/player/bosses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/player/boss/encounter")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/player/bosses/history")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/player/bosses/" + randomUuid() + "/start"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/player/boss/encounter/stage/submit"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("the Oracle's stages run anagram, arithmetic, then cipher — and it can be beaten")
    void oracleUsesGenerativeFamilies() throws Exception {
        String email = "boss_oracle@example.com";
        String token = signInNewPlayer("boss_oracle", email);

        JsonNode oracle = findBoss(getData(token, "/api/v1/player/bosses"), "THE_ORACLE");
        assertThat(oracle).isNotNull();
        assertThat(oracle.path("requiredLevel").asInt()).isEqualTo(16);
        assertThat(oracle.path("stages")).hasSize(3);
        assertThat(oracle.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ANAGRAM");
        assertThat(oracle.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ARITHMETIC");
        assertThat(oracle.path("stages").get(2).path("puzzleType").asText()).isEqualTo("CIPHER");

        levelUpTo(email, 16);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_ORACLE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Sphinx's stages are all generative families — and it can be beaten")
    void sphinxUsesOnlyGenerativeFamilies() throws Exception {
        String email = "boss_sphinx@example.com";
        String token = signInNewPlayer("boss_sphinx", email);

        JsonNode sphinx = findBoss(getData(token, "/api/v1/player/bosses"), "THE_SPHINX");
        assertThat(sphinx).isNotNull();
        assertThat(sphinx.path("requiredLevel").asInt()).isEqualTo(22);
        assertThat(sphinx.path("stages")).hasSize(3);
        assertThat(sphinx.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ARITHMETIC");
        assertThat(sphinx.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ANAGRAM");
        assertThat(sphinx.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ARITHMETIC");

        levelUpTo(email, 22);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_SPHINX"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Warden's stages run pattern, timed, pattern — and it can be beaten")
    void wardenUsesPatternAndTimed() throws Exception {
        String email = "boss_warden@example.com";
        String token = signInNewPlayer("boss_warden", email);

        JsonNode warden = findBoss(getData(token, "/api/v1/player/bosses"), "THE_WARDEN");
        assertThat(warden).isNotNull();
        assertThat(warden.path("requiredLevel").asInt()).isEqualTo(18);
        assertThat(warden.path("stages")).hasSize(3);
        assertThat(warden.path("stages").get(0).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(warden.path("stages").get(1).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(warden.path("stages").get(2).path("puzzleType").asText()).isEqualTo("PATTERN");

        levelUpTo(email, 18);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_WARDEN"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Mnemonist's stages run memory, anagram, memory — and it can be beaten")
    void mnemonistUsesMemoryFamily() throws Exception {
        String email = "boss_mnemonist@example.com";
        String token = signInNewPlayer("boss_mnemonist", email);

        JsonNode mnemonist = findBoss(getData(token, "/api/v1/player/bosses"), "THE_MNEMONIST");
        assertThat(mnemonist).isNotNull();
        assertThat(mnemonist.path("requiredLevel").asInt()).isEqualTo(14);
        assertThat(mnemonist.path("stages")).hasSize(3);
        assertThat(mnemonist.path("stages").get(0).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(mnemonist.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ANAGRAM");
        assertThat(mnemonist.path("stages").get(2).path("puzzleType").asText()).isEqualTo("MEMORY");

        levelUpTo(email, 14);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_MNEMONIST"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Overflow's stages run binary, cipher, binary — and it can be beaten")
    void overflowUsesBinaryFamily() throws Exception {
        String email = "boss_overflow@example.com";
        String token = signInNewPlayer("boss_overflow", email);

        JsonNode overflow = findBoss(getData(token, "/api/v1/player/bosses"), "THE_OVERFLOW");
        assertThat(overflow).isNotNull();
        assertThat(overflow.path("requiredLevel").asInt()).isEqualTo(12);
        assertThat(overflow.path("stages")).hasSize(3);
        assertThat(overflow.path("stages").get(0).path("puzzleType").asText()).isEqualTo("BINARY");
        assertThat(overflow.path("stages").get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(overflow.path("stages").get(2).path("puzzleType").asText()).isEqualTo("BINARY");

        levelUpTo(email, 12);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_OVERFLOW"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Navigator's stages run coords, pattern, coords — and it can be beaten")
    void navigatorUsesCoordsFamily() throws Exception {
        String email = "boss_navigator@example.com";
        String token = signInNewPlayer("boss_navigator", email);

        JsonNode navigator = findBoss(getData(token, "/api/v1/player/bosses"), "THE_NAVIGATOR");
        assertThat(navigator).isNotNull();
        assertThat(navigator.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(navigator.path("stages")).hasSize(3);
        assertThat(navigator.path("stages").get(0).path("puzzleType").asText()).isEqualTo("COORDS");
        assertThat(navigator.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(navigator.path("stages").get(2).path("puzzleType").asText()).isEqualTo("COORDS");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_NAVIGATOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Labyrinth's stages run grid, sequence, grid — and it can be beaten")
    void labyrinthUsesGridFamily() throws Exception {
        String email = "boss_labyrinth@example.com";
        String token = signInNewPlayer("boss_labyrinth", email);

        JsonNode labyrinth = findBoss(getData(token, "/api/v1/player/bosses"), "THE_LABYRINTH");
        assertThat(labyrinth).isNotNull();
        assertThat(labyrinth.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(labyrinth.path("stages")).hasSize(3);
        assertThat(labyrinth.path("stages").get(0).path("puzzleType").asText()).isEqualTo("GRID");
        assertThat(labyrinth.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(labyrinth.path("stages").get(2).path("puzzleType").asText()).isEqualTo("GRID");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_LABYRINTH"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Caesar's stages run roman, pattern, roman — and it can be beaten")
    void caesarUsesRomanFamily() throws Exception {
        String email = "boss_caesar@example.com";
        String token = signInNewPlayer("boss_caesar", email);

        JsonNode caesar = findBoss(getData(token, "/api/v1/player/bosses"), "THE_CAESAR");
        assertThat(caesar).isNotNull();
        assertThat(caesar.path("requiredLevel").asInt()).isEqualTo(28);
        assertThat(caesar.path("stages")).hasSize(3);
        assertThat(caesar.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ROMAN");
        assertThat(caesar.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(caesar.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ROMAN");

        levelUpTo(email, 28);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_CAESAR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Chronometer's stages run clock, logic, clock — and it can be beaten")
    void chronometerUsesClockFamily() throws Exception {
        String email = "boss_chronometer@example.com";
        String token = signInNewPlayer("boss_chrono", email);

        JsonNode chronometer = findBoss(getData(token, "/api/v1/player/bosses"), "THE_CHRONOMETER");
        assertThat(chronometer).isNotNull();
        assertThat(chronometer.path("requiredLevel").asInt()).isEqualTo(29);
        assertThat(chronometer.path("stages")).hasSize(3);
        assertThat(chronometer.path("stages").get(0).path("puzzleType").asText()).isEqualTo("CLOCK");
        assertThat(chronometer.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(chronometer.path("stages").get(2).path("puzzleType").asText()).isEqualTo("CLOCK");

        levelUpTo(email, 29);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_CHRONOMETER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Alchemist's stages run equation, sequence, equation — and it can be beaten")
    void alchemistUsesEquationFamily() throws Exception {
        String email = "boss_alchemist@example.com";
        String token = signInNewPlayer("boss_alch", email);

        JsonNode alchemist = findBoss(getData(token, "/api/v1/player/bosses"), "THE_ALCHEMIST");
        assertThat(alchemist).isNotNull();
        assertThat(alchemist.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(alchemist.path("stages")).hasSize(3);
        assertThat(alchemist.path("stages").get(0).path("puzzleType").asText()).isEqualTo("EQUATION");
        assertThat(alchemist.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(alchemist.path("stages").get(2).path("puzzleType").asText()).isEqualTo("EQUATION");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_ALCHEMIST"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Divider's stages run fraction, arithmetic, fraction — and it can be beaten")
    void dividerUsesFractionFamily() throws Exception {
        String email = "boss_divider@example.com";
        String token = signInNewPlayer("boss_div", email);

        JsonNode divider = findBoss(getData(token, "/api/v1/player/bosses"), "THE_DIVIDER");
        assertThat(divider).isNotNull();
        assertThat(divider.path("requiredLevel").asInt()).isEqualTo(25);
        assertThat(divider.path("stages")).hasSize(3);
        assertThat(divider.path("stages").get(0).path("puzzleType").asText()).isEqualTo("FRACTION");
        assertThat(divider.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ARITHMETIC");
        assertThat(divider.path("stages").get(2).path("puzzleType").asText()).isEqualTo("FRACTION");

        levelUpTo(email, 25);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_DIVIDER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Indivisible's stages run prime, sequence, prime — and it can be beaten")
    void indivisibleUsesPrimeFamily() throws Exception {
        String email = "boss_indivisible@example.com";
        String token = signInNewPlayer("boss_indiv", email);

        JsonNode indivisible = findBoss(getData(token, "/api/v1/player/bosses"), "THE_INDIVISIBLE");
        assertThat(indivisible).isNotNull();
        assertThat(indivisible.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(indivisible.path("stages")).hasSize(3);
        assertThat(indivisible.path("stages").get(0).path("puzzleType").asText()).isEqualTo("PRIME");
        assertThat(indivisible.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(indivisible.path("stages").get(2).path("puzzleType").asText()).isEqualTo("PRIME");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_INDIVISIBLE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Bargain's stages run percentage, arithmetic, percentage — and it can be beaten")
    void bargainUsesPercentageFamily() throws Exception {
        String email = "boss_bargain@example.com";
        String token = signInNewPlayer("boss_bargain", email);

        JsonNode bargain = findBoss(getData(token, "/api/v1/player/bosses"), "THE_BARGAIN");
        assertThat(bargain).isNotNull();
        assertThat(bargain.path("requiredLevel").asInt()).isEqualTo(23);
        assertThat(bargain.path("stages")).hasSize(3);
        assertThat(bargain.path("stages").get(0).path("puzzleType").asText()).isEqualTo("PERCENTAGE");
        assertThat(bargain.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ARITHMETIC");
        assertThat(bargain.path("stages").get(2).path("puzzleType").asText()).isEqualTo("PERCENTAGE");

        levelUpTo(email, 23);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_BARGAIN"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Factor's stages run gcdlcm, pattern, gcdlcm — and it can be beaten")
    void factorUsesGcdLcmFamily() throws Exception {
        String email = "boss_factor@example.com";
        String token = signInNewPlayer("boss_factor", email);

        JsonNode factor = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FACTOR");
        assertThat(factor).isNotNull();
        assertThat(factor.path("requiredLevel").asInt()).isEqualTo(21);
        assertThat(factor.path("stages")).hasSize(3);
        assertThat(factor.path("stages").get(0).path("puzzleType").asText()).isEqualTo("GCDLCM");
        assertThat(factor.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(factor.path("stages").get(2).path("puzzleType").asText()).isEqualTo("GCDLCM");

        levelUpTo(email, 21);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_FACTOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Thermostat's stages run temperature, logic, temperature — and it can be beaten")
    void thermostatUsesTemperatureFamily() throws Exception {
        String email = "boss_thermostat@example.com";
        String token = signInNewPlayer("boss_thermo", email);

        JsonNode thermostat = findBoss(getData(token, "/api/v1/player/bosses"), "THE_THERMOSTAT");
        assertThat(thermostat).isNotNull();
        assertThat(thermostat.path("requiredLevel").asInt()).isEqualTo(22);
        assertThat(thermostat.path("stages")).hasSize(3);
        assertThat(thermostat.path("stages").get(0).path("puzzleType").asText()).isEqualTo("TEMPERATURE");
        assertThat(thermostat.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(thermostat.path("stages").get(2).path("puzzleType").asText()).isEqualTo("TEMPERATURE");

        levelUpTo(email, 22);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_THERMOSTAT"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Ruler's stages run length, pattern, length — and it can be beaten")
    void rulerUsesLengthFamily() throws Exception {
        String email = "boss_ruler@example.com";
        String token = signInNewPlayer("boss_ruler", email);

        JsonNode ruler = findBoss(getData(token, "/api/v1/player/bosses"), "THE_RULER");
        assertThat(ruler).isNotNull();
        assertThat(ruler.path("requiredLevel").asInt()).isEqualTo(19);
        assertThat(ruler.path("stages")).hasSize(3);
        assertThat(ruler.path("stages").get(0).path("puzzleType").asText()).isEqualTo("LENGTH");
        assertThat(ruler.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(ruler.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LENGTH");

        levelUpTo(email, 19);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_RULER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Scale's stages run weight, sequence, weight — and it can be beaten")
    void scaleUsesWeightFamily() throws Exception {
        String email = "boss_scale@example.com";
        String token = signInNewPlayer("boss_scale", email);

        JsonNode scale = findBoss(getData(token, "/api/v1/player/bosses"), "THE_SCALE");
        assertThat(scale).isNotNull();
        assertThat(scale.path("requiredLevel").asInt()).isEqualTo(17);
        assertThat(scale.path("stages")).hasSize(3);
        assertThat(scale.path("stages").get(0).path("puzzleType").asText()).isEqualTo("WEIGHT");
        assertThat(scale.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(scale.path("stages").get(2).path("puzzleType").asText()).isEqualTo("WEIGHT");

        levelUpTo(email, 17);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_SCALE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Exponent's stages run powers, cipher, powers — and it can be beaten")
    void exponentUsesPowersFamily() throws Exception {
        String email = "boss_exponent@example.com";
        String token = signInNewPlayer("boss_exp", email);

        JsonNode exponent = findBoss(getData(token, "/api/v1/player/bosses"), "THE_EXPONENT");
        assertThat(exponent).isNotNull();
        assertThat(exponent.path("requiredLevel").asInt()).isEqualTo(15);
        assertThat(exponent.path("stages")).hasSize(3);
        assertThat(exponent.path("stages").get(0).path("puzzleType").asText()).isEqualTo("POWERS");
        assertThat(exponent.path("stages").get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(exponent.path("stages").get(2).path("puzzleType").asText()).isEqualTo("POWERS");

        levelUpTo(email, 15);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_EXPONENT"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Velocity's stages run speed, timed, speed — and it can be beaten")
    void velocityUsesSpeedFamily() throws Exception {
        String email = "boss_velocity@example.com";
        String token = signInNewPlayer("boss_vel", email);

        JsonNode velocity = findBoss(getData(token, "/api/v1/player/bosses"), "THE_VELOCITY");
        assertThat(velocity).isNotNull();
        assertThat(velocity.path("requiredLevel").asInt()).isEqualTo(13);
        assertThat(velocity.path("stages")).hasSize(3);
        assertThat(velocity.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SPEED");
        assertThat(velocity.path("stages").get(1).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(velocity.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SPEED");

        levelUpTo(email, 13);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_VELOCITY"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Combinator's stages run combinatorics, logic, combinatorics — and it can be beaten")
    void combinatorUsesCombinatoricsFamily() throws Exception {
        String email = "boss_combinator@example.com";
        String token = signInNewPlayer("boss_comb", email);

        JsonNode combinator = findBoss(getData(token, "/api/v1/player/bosses"), "THE_COMBINATOR");
        assertThat(combinator).isNotNull();
        assertThat(combinator.path("requiredLevel").asInt()).isEqualTo(11);
        assertThat(combinator.path("stages")).hasSize(3);
        assertThat(combinator.path("stages").get(0).path("puzzleType").asText()).isEqualTo("COMBINATORICS");
        assertThat(combinator.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(combinator.path("stages").get(2).path("puzzleType").asText()).isEqualTo("COMBINATORICS");

        levelUpTo(email, 11);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_COMBINATOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Square's stages run area, sequence, area — and it can be beaten")
    void squareUsesAreaFamily() throws Exception {
        String email = "boss_square@example.com";
        String token = signInNewPlayer("boss_square", email);

        JsonNode square = findBoss(getData(token, "/api/v1/player/bosses"), "THE_SQUARE");
        assertThat(square).isNotNull();
        assertThat(square.path("requiredLevel").asInt()).isEqualTo(9);
        assertThat(square.path("stages")).hasSize(3);
        assertThat(square.path("stages").get(0).path("puzzleType").asText()).isEqualTo("AREA");
        assertThat(square.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(square.path("stages").get(2).path("puzzleType").asText()).isEqualTo("AREA");

        levelUpTo(email, 9);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_SQUARE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Tank's stages run volume, logic, volume — and it can be beaten")
    void tankUsesVolumeFamily() throws Exception {
        String email = "boss_tank@example.com";
        String token = signInNewPlayer("boss_tank", email);

        JsonNode tank = findBoss(getData(token, "/api/v1/player/bosses"), "THE_TANK");
        assertThat(tank).isNotNull();
        assertThat(tank.path("requiredLevel").asInt()).isEqualTo(8);
        assertThat(tank.path("stages")).hasSize(3);
        assertThat(tank.path("stages").get(0).path("puzzleType").asText()).isEqualTo("VOLUME");
        assertThat(tank.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(tank.path("stages").get(2).path("puzzleType").asText()).isEqualTo("VOLUME");

        levelUpTo(email, 8);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_TANK"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Deadline's stages run duration, timed, duration — and it can be beaten")
    void deadlineUsesDurationFamily() throws Exception {
        String email = "boss_deadline@example.com";
        String token = signInNewPlayer("boss_deadline", email);

        JsonNode deadline = findBoss(getData(token, "/api/v1/player/bosses"), "THE_DEADLINE");
        assertThat(deadline).isNotNull();
        assertThat(deadline.path("requiredLevel").asInt()).isEqualTo(7);
        assertThat(deadline.path("stages")).hasSize(3);
        assertThat(deadline.path("stages").get(0).path("puzzleType").asText()).isEqualTo("DURATION");
        assertThat(deadline.path("stages").get(1).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(deadline.path("stages").get(2).path("puzzleType").asText()).isEqualTo("DURATION");

        levelUpTo(email, 7);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_DEADLINE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Approximator's stages run rounding, sequence, rounding — and it can be beaten")
    void approximatorUsesRoundingFamily() throws Exception {
        String email = "boss_approximator@example.com";
        String token = signInNewPlayer("boss_approx", email);

        JsonNode approximator = findBoss(getData(token, "/api/v1/player/bosses"), "THE_APPROXIMATOR");
        assertThat(approximator).isNotNull();
        assertThat(approximator.path("requiredLevel").asInt()).isEqualTo(20);
        assertThat(approximator.path("stages")).hasSize(3);
        assertThat(approximator.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ROUNDING");
        assertThat(approximator.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(approximator.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ROUNDING");

        levelUpTo(email, 20);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_APPROXIMATOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Radical's stages run roots, pattern, roots — and it can be beaten")
    void radicalUsesRootsFamily() throws Exception {
        String email = "boss_radical@example.com";
        String token = signInNewPlayer("boss_radical", email);

        JsonNode radical = findBoss(getData(token, "/api/v1/player/bosses"), "THE_RADICAL");
        assertThat(radical).isNotNull();
        assertThat(radical.path("requiredLevel").asInt()).isEqualTo(28);
        assertThat(radical.path("stages")).hasSize(3);
        assertThat(radical.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ROOTS");
        assertThat(radical.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(radical.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ROOTS");

        levelUpTo(email, 28);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_RADICAL"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Logarithm's stages run logarithms, logic, logarithms — and it can be beaten")
    void logarithmUsesLogarithmsFamily() throws Exception {
        String email = "boss_logarithm@example.com";
        String token = signInNewPlayer("boss_log", email);

        JsonNode logarithm = findBoss(getData(token, "/api/v1/player/bosses"), "THE_LOGARITHM");
        assertThat(logarithm).isNotNull();
        assertThat(logarithm.path("requiredLevel").asInt()).isEqualTo(18);
        assertThat(logarithm.path("stages")).hasSize(3);
        assertThat(logarithm.path("stages").get(0).path("puzzleType").asText()).isEqualTo("LOGARITHMS");
        assertThat(logarithm.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(logarithm.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LOGARITHMS");

        levelUpTo(email, 18);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_LOGARITHM"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Average's stages run statistics, pattern, statistics — and it can be beaten")
    void averageUsesStatisticsFamily() throws Exception {
        String email = "boss_average@example.com";
        String token = signInNewPlayer("boss_avg", email);

        JsonNode average = findBoss(getData(token, "/api/v1/player/bosses"), "THE_AVERAGE");
        assertThat(average).isNotNull();
        assertThat(average.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(average.path("stages")).hasSize(3);
        assertThat(average.path("stages").get(0).path("puzzleType").asText()).isEqualTo("STATISTICS");
        assertThat(average.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(average.path("stages").get(2).path("puzzleType").asText()).isEqualTo("STATISTICS");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_AVERAGE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Factorial's stages run factorial, sequence, factorial — and it can be beaten")
    void factorialUsesFactorialFamily() throws Exception {
        String email = "boss_factorial@example.com";
        String token = signInNewPlayer("boss_fact", email);

        JsonNode factorial = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FACTORIAL");
        assertThat(factorial).isNotNull();
        assertThat(factorial.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(factorial.path("stages")).hasSize(3);
        assertThat(factorial.path("stages").get(0).path("puzzleType").asText()).isEqualTo("FACTORIAL");
        assertThat(factorial.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(factorial.path("stages").get(2).path("puzzleType").asText()).isEqualTo("FACTORIAL");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_FACTORIAL"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Revenant's stages are all-ELITE classics, returning harder — and it can be beaten")
    void revenantUsesClassicElites() throws Exception {
        String email = "boss_revenant@example.com";
        String token = signInNewPlayer("boss_revenant", email);

        JsonNode revenant = findBoss(getData(token, "/api/v1/player/bosses"), "THE_REVENANT");
        assertThat(revenant).isNotNull();
        assertThat(revenant.path("requiredLevel").asInt()).isEqualTo(29);
        assertThat(revenant.path("stages")).hasSize(3);
        assertThat(revenant.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(revenant.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(revenant.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LOGIC");

        levelUpTo(email, 29);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_REVENANT"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Protractor's stages run angles, logic, angles — and it can be beaten")
    void protractorUsesAnglesFamily() throws Exception {
        String email = "boss_protractor@example.com";
        String token = signInNewPlayer("boss_prot", email);

        JsonNode protractor = findBoss(getData(token, "/api/v1/player/bosses"), "THE_PROTRACTOR");
        assertThat(protractor).isNotNull();
        assertThat(protractor.path("requiredLevel").asInt()).isEqualTo(14);
        assertThat(protractor.path("stages")).hasSize(3);
        assertThat(protractor.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ANGLES");
        assertThat(protractor.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(protractor.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ANGLES");

        levelUpTo(email, 14);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_PROTRACTOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Codebook's stages run a1z26, pattern, a1z26 — and it can be beaten")
    void codebookUsesA1z26Family() throws Exception {
        String email = "boss_codebook@example.com";
        String token = signInNewPlayer("boss_codebook", email);

        JsonNode codebook = findBoss(getData(token, "/api/v1/player/bosses"), "THE_CODEBOOK");
        assertThat(codebook).isNotNull();
        assertThat(codebook.path("requiredLevel").asInt()).isEqualTo(10);
        assertThat(codebook.path("stages")).hasSize(3);
        assertThat(codebook.path("stages").get(0).path("puzzleType").asText()).isEqualTo("A1Z26");
        assertThat(codebook.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(codebook.path("stages").get(2).path("puzzleType").asText()).isEqualTo("A1Z26");

        levelUpTo(email, 10);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_CODEBOOK"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Meridian's stages run zone, logic, zone — and it can be beaten")
    void meridianUsesZoneFamily() throws Exception {
        String email = "boss_meridian@example.com";
        String token = signInNewPlayer("boss_meridian", email);

        JsonNode meridian = findBoss(getData(token, "/api/v1/player/bosses"), "THE_MERIDIAN");
        assertThat(meridian).isNotNull();
        assertThat(meridian.path("requiredLevel").asInt()).isEqualTo(22);
        assertThat(meridian.path("stages")).hasSize(3);
        assertThat(meridian.path("stages").get(0).path("puzzleType").asText()).isEqualTo("ZONE");
        assertThat(meridian.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(meridian.path("stages").get(2).path("puzzleType").asText()).isEqualTo("ZONE");

        levelUpTo(email, 22);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_MERIDIAN"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Function's stages run functions, sequence, functions — and it can be beaten")
    void functionUsesFunctionsFamily() throws Exception {
        String email = "boss_function@example.com";
        String token = signInNewPlayer("boss_func", email);

        JsonNode function = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FUNCTION");
        assertThat(function).isNotNull();
        assertThat(function.path("requiredLevel").asInt()).isEqualTo(19);
        assertThat(function.path("stages")).hasSize(3);
        assertThat(function.path("stages").get(0).path("puzzleType").asText()).isEqualTo("FUNCTIONS");
        assertThat(function.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(function.path("stages").get(2).path("puzzleType").asText()).isEqualTo("FUNCTIONS");

        levelUpTo(email, 19);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_FUNCTION"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Sentinel's stages run timed, pattern, cipher at ELITE — and it can be beaten")
    void sentinelUsesWatchElites() throws Exception {
        String email = "boss_sentinel@example.com";
        String token = signInNewPlayer("boss_sentinel", email);

        JsonNode sentinel = findBoss(getData(token, "/api/v1/player/bosses"), "THE_SENTINEL");
        assertThat(sentinel).isNotNull();
        assertThat(sentinel.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(sentinel.path("stages")).hasSize(3);
        assertThat(sentinel.path("stages").get(0).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(sentinel.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(sentinel.path("stages").get(2).path("puzzleType").asText()).isEqualTo("CIPHER");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_SENTINEL"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Gap's stages run distance, sequence, distance — and it can be beaten")
    void gapUsesDistanceFamily() throws Exception {
        String email = "boss_gap@example.com";
        String token = signInNewPlayer("boss_gap", email);

        JsonNode gap = findBoss(getData(token, "/api/v1/player/bosses"), "THE_GAP");
        assertThat(gap).isNotNull();
        assertThat(gap.path("requiredLevel").asInt()).isEqualTo(25);
        assertThat(gap.path("stages")).hasSize(3);
        assertThat(gap.path("stages").get(0).path("puzzleType").asText()).isEqualTo("DISTANCE");
        assertThat(gap.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(gap.path("stages").get(2).path("puzzleType").asText()).isEqualTo("DISTANCE");

        levelUpTo(email, 25);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_GAP"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Gatekeeper's stages run logic, sequence, pattern at ELITE — and it can be beaten")
    void gatekeeperUsesGateElites() throws Exception {
        String email = "boss_gatekeeper@example.com";
        String token = signInNewPlayer("boss_gate", email);

        JsonNode gatekeeper = findBoss(getData(token, "/api/v1/player/bosses"), "THE_GATEKEEPER");
        assertThat(gatekeeper).isNotNull();
        assertThat(gatekeeper.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(gatekeeper.path("stages")).hasSize(3);
        assertThat(gatekeeper.path("stages").get(0).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(gatekeeper.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(gatekeeper.path("stages").get(2).path("puzzleType").asText()).isEqualTo("PATTERN");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_GATEKEEPER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Odds's stages run probability, cipher, probability — and it can be beaten")
    void oddsUsesProbabilityFamily() throws Exception {
        String email = "boss_odds@example.com";
        String token = signInNewPlayer("boss_odds", email);

        JsonNode odds = findBoss(getData(token, "/api/v1/player/bosses"), "THE_ODDS");
        assertThat(odds).isNotNull();
        assertThat(odds.path("requiredLevel").asInt()).isEqualTo(21);
        assertThat(odds.path("stages")).hasSize(3);
        assertThat(odds.path("stages").get(0).path("puzzleType").asText()).isEqualTo("PROBABILITY");
        assertThat(odds.path("stages").get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(odds.path("stages").get(2).path("puzzleType").asText()).isEqualTo("PROBABILITY");

        levelUpTo(email, 21);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_ODDS"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Relic's stages run memory, anagram, cipher at ELITE — and it can be beaten")
    void relicUsesArchiveElites() throws Exception {
        String email = "boss_relic@example.com";
        String token = signInNewPlayer("boss_relic", email);

        JsonNode relic = findBoss(getData(token, "/api/v1/player/bosses"), "THE_RELIC");
        assertThat(relic).isNotNull();
        assertThat(relic.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(relic.path("stages")).hasSize(3);
        assertThat(relic.path("stages").get(0).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(relic.path("stages").get(1).path("puzzleType").asText()).isEqualTo("ANAGRAM");
        assertThat(relic.path("stages").get(2).path("puzzleType").asText()).isEqualTo("CIPHER");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_RELIC"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("Vieta's stages run vieta, pattern, vieta — and it can be beaten")
    void vietaUsesVietaFamily() throws Exception {
        String email = "boss_vieta@example.com";
        String token = signInNewPlayer("boss_vieta", email);

        JsonNode vieta = findBoss(getData(token, "/api/v1/player/bosses"), "THE_VIETA");
        assertThat(vieta).isNotNull();
        assertThat(vieta.path("requiredLevel").asInt()).isEqualTo(23);
        assertThat(vieta.path("stages")).hasSize(3);
        assertThat(vieta.path("stages").get(0).path("puzzleType").asText()).isEqualTo("VIETA");
        assertThat(vieta.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(vieta.path("stages").get(2).path("puzzleType").asText()).isEqualTo("VIETA");

        levelUpTo(email, 23);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_VIETA"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Hexadecimal's stages run hex, cipher, hex — and it can be beaten")
    void hexadecimalUsesHexFamily() throws Exception {
        String email = "boss_hexadecimal@example.com";
        String token = signInNewPlayer("boss_hex", email);

        JsonNode hexadecimal = findBoss(getData(token, "/api/v1/player/bosses"), "THE_HEXADECIMAL");
        assertThat(hexadecimal).isNotNull();
        assertThat(hexadecimal.path("requiredLevel").asInt()).isEqualTo(19);
        assertThat(hexadecimal.path("stages")).hasSize(3);
        assertThat(hexadecimal.path("stages").get(0).path("puzzleType").asText()).isEqualTo("HEX");
        assertThat(hexadecimal.path("stages").get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(hexadecimal.path("stages").get(2).path("puzzleType").asText()).isEqualTo("HEX");

        levelUpTo(email, 19);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_HEXADECIMAL"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Observer's stages run pattern, logic, sequence at ELITE — and it can be beaten")
    void observerUsesWatchElites() throws Exception {
        String email = "boss_observer@example.com";
        String token = signInNewPlayer("boss_observer", email);

        JsonNode observer = findBoss(getData(token, "/api/v1/player/bosses"), "THE_OBSERVER");
        assertThat(observer).isNotNull();
        assertThat(observer.path("requiredLevel").asInt()).isEqualTo(20);
        assertThat(observer.path("stages")).hasSize(3);
        assertThat(observer.path("stages").get(0).path("puzzleType").asText()).isEqualTo("PATTERN");
        assertThat(observer.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(observer.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SEQUENCE");

        levelUpTo(email, 20);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_OBSERVER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Golden Ratio's stages run fibonacci, sequence, fibonacci — and it can be beaten")
    void goldenRatioUsesFibonacciFamily() throws Exception {
        String email = "boss_golden@example.com";
        String token = signInNewPlayer("boss_golden", email);

        JsonNode golden = findBoss(getData(token, "/api/v1/player/bosses"), "THE_GOLDEN_RATIO");
        assertThat(golden).isNotNull();
        assertThat(golden.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(golden.path("stages")).hasSize(3);
        assertThat(golden.path("stages").get(0).path("puzzleType").asText()).isEqualTo("FIBONACCI");
        assertThat(golden.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(golden.path("stages").get(2).path("puzzleType").asText()).isEqualTo("FIBONACCI");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_GOLDEN_RATIO"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Curator's stages run cipher, memory, sequence at ELITE — and it can be beaten")
    void curatorUsesArchiveElites() throws Exception {
        String email = "boss_curator@example.com";
        String token = signInNewPlayer("boss_curator", email);

        JsonNode curator = findBoss(getData(token, "/api/v1/player/bosses"), "THE_CURATOR");
        assertThat(curator).isNotNull();
        assertThat(curator.path("requiredLevel").asInt()).isEqualTo(25);
        assertThat(curator.path("stages")).hasSize(3);
        assertThat(curator.path("stages").get(0).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(curator.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(curator.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SEQUENCE");

        levelUpTo(email, 25);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_CURATOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Gradient's stages run slope, coords, slope — and it can be beaten")
    void gradientUsesSlopeCoordsSlope() throws Exception {
        String email = "boss_gradient@example.com";
        String token = signInNewPlayer("boss_gradient", email);

        JsonNode gradient = findBoss(getData(token, "/api/v1/player/bosses"), "THE_GRADIENT");
        assertThat(gradient).isNotNull();
        assertThat(gradient.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(gradient.path("stages")).hasSize(3);
        assertThat(gradient.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SLOPE");
        assertThat(gradient.path("stages").get(1).path("puzzleType").asText()).isEqualTo("COORDS");
        assertThat(gradient.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SLOPE");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_GRADIENT"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Intruder's stages run grid, memory, logic at ELITE — and it can be beaten")
    void intruderUsesDarkElites() throws Exception {
        String email = "boss_intruder@example.com";
        String token = signInNewPlayer("boss_intruder", email);

        JsonNode intruder = findBoss(getData(token, "/api/v1/player/bosses"), "THE_INTRUDER");
        assertThat(intruder).isNotNull();
        assertThat(intruder.path("requiredLevel").asInt()).isEqualTo(28);
        assertThat(intruder.path("stages")).hasSize(3);
        assertThat(intruder.path("stages").get(0).path("puzzleType").asText()).isEqualTo("GRID");
        assertThat(intruder.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(intruder.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LOGIC");

        levelUpTo(email, 28);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_INTRUDER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Determinant's stages run matrix, sequence, matrix — and it can be beaten")
    void determinantUsesMatrixSequenceMatrix() throws Exception {
        String email = "boss_determinant@example.com";
        String token = signInNewPlayer("boss_determinant", email);

        JsonNode determinant = findBoss(getData(token, "/api/v1/player/bosses"), "THE_DETERMINANT");
        assertThat(determinant).isNotNull();
        assertThat(determinant.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(determinant.path("stages")).hasSize(3);
        assertThat(determinant.path("stages").get(0).path("puzzleType").asText()).isEqualTo("MATRIX");
        assertThat(determinant.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(determinant.path("stages").get(2).path("puzzleType").asText()).isEqualTo("MATRIX");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_DETERMINANT"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Vigil's stages run timed, matrix, logic at ELITE — and it can be beaten")
    void vigilUsesTimedMatrixLogic() throws Exception {
        String email = "boss_vigil@example.com";
        String token = signInNewPlayer("boss_vigil", email);

        JsonNode vigil = findBoss(getData(token, "/api/v1/player/bosses"), "THE_VIGIL");
        assertThat(vigil).isNotNull();
        assertThat(vigil.path("requiredLevel").asInt()).isEqualTo(29);
        assertThat(vigil.path("stages")).hasSize(3);
        assertThat(vigil.path("stages").get(0).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(vigil.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MATRIX");
        assertThat(vigil.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LOGIC");

        levelUpTo(email, 29);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_VIGIL"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Imaginary's stages run complex, coords, complex — and it can be beaten")
    void imaginaryUsesComplexCoordsComplex() throws Exception {
        String email = "boss_imaginary@example.com";
        String token = signInNewPlayer("boss_imaginary", email);

        JsonNode imaginary = findBoss(getData(token, "/api/v1/player/bosses"), "THE_IMAGINARY");
        assertThat(imaginary).isNotNull();
        assertThat(imaginary.path("requiredLevel").asInt()).isEqualTo(25);
        assertThat(imaginary.path("stages")).hasSize(3);
        assertThat(imaginary.path("stages").get(0).path("puzzleType").asText()).isEqualTo("COMPLEX");
        assertThat(imaginary.path("stages").get(1).path("puzzleType").asText()).isEqualTo("COORDS");
        assertThat(imaginary.path("stages").get(2).path("puzzleType").asText()).isEqualTo("COMPLEX");

        levelUpTo(email, 25);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_IMAGINARY"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Herald's stages run complex, memory, timed at ELITE — and it can be beaten")
    void heraldUsesComplexMemoryTimed() throws Exception {
        String email = "boss_herald@example.com";
        String token = signInNewPlayer("boss_herald", email);

        JsonNode herald = findBoss(getData(token, "/api/v1/player/bosses"), "THE_HERALD");
        assertThat(herald).isNotNull();
        assertThat(herald.path("requiredLevel").asInt()).isEqualTo(30);
        assertThat(herald.path("stages")).hasSize(3);
        assertThat(herald.path("stages").get(0).path("puzzleType").asText()).isEqualTo("COMPLEX");
        assertThat(herald.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(herald.path("stages").get(2).path("puzzleType").asText()).isEqualTo("TIMED");

        levelUpTo(email, 30);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_HERALD"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Vector's stages run vectors, distance, vectors — and it can be beaten")
    void vectorUsesVectorsDistanceVectors() throws Exception {
        String email = "boss_vector@example.com";
        String token = signInNewPlayer("boss_vector", email);

        JsonNode vector = findBoss(getData(token, "/api/v1/player/bosses"), "THE_VECTOR");
        assertThat(vector).isNotNull();
        assertThat(vector.path("requiredLevel").asInt()).isEqualTo(23);
        assertThat(vector.path("stages")).hasSize(3);
        assertThat(vector.path("stages").get(0).path("puzzleType").asText()).isEqualTo("VECTORS");
        assertThat(vector.path("stages").get(1).path("puzzleType").asText()).isEqualTo("DISTANCE");
        assertThat(vector.path("stages").get(2).path("puzzleType").asText()).isEqualTo("VECTORS");

        levelUpTo(email, 23);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_VECTOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Tensor's stages run vectors, grid, vectors at ELITE — and it can be beaten")
    void tensorUsesVectorsGridVectors() throws Exception {
        String email = "boss_tensor@example.com";
        String token = signInNewPlayer("boss_tensor", email);

        JsonNode tensor = findBoss(getData(token, "/api/v1/player/bosses"), "THE_TENSOR");
        assertThat(tensor).isNotNull();
        assertThat(tensor.path("requiredLevel").asInt()).isEqualTo(28);
        assertThat(tensor.path("stages")).hasSize(3);
        assertThat(tensor.path("stages").get(0).path("puzzleType").asText()).isEqualTo("VECTORS");
        assertThat(tensor.path("stages").get(1).path("puzzleType").asText()).isEqualTo("GRID");
        assertThat(tensor.path("stages").get(2).path("puzzleType").asText()).isEqualTo("VECTORS");

        levelUpTo(email, 28);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_TENSOR"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Union's stages run sets, statistics, sets — and it can be beaten")
    void unionUsesSetsStatisticsSets() throws Exception {
        String email = "boss_union@example.com";
        String token = signInNewPlayer("boss_union", email);

        JsonNode union = findBoss(getData(token, "/api/v1/player/bosses"), "THE_UNION");
        assertThat(union).isNotNull();
        assertThat(union.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(union.path("stages")).hasSize(3);
        assertThat(union.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SETS");
        assertThat(union.path("stages").get(1).path("puzzleType").asText()).isEqualTo("STATISTICS");
        assertThat(union.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SETS");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_UNION"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Venn's stages run sets, memory, sets at ELITE — and it can be beaten")
    void vennUsesSetsMemorySets() throws Exception {
        String email = "boss_venn@example.com";
        String token = signInNewPlayer("boss_venn", email);

        JsonNode venn = findBoss(getData(token, "/api/v1/player/bosses"), "THE_VENN");
        assertThat(venn).isNotNull();
        assertThat(venn.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(venn.path("stages")).hasSize(3);
        assertThat(venn.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SETS");
        assertThat(venn.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(venn.path("stages").get(2).path("puzzleType").asText()).isEqualTo("SETS");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_VENN"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Crew's stages run work, timed, work — and it can be beaten")
    void crewUsesWorkTimedWork() throws Exception {
        String email = "boss_crew@example.com";
        String token = signInNewPlayer("boss_crew", email);

        JsonNode crew = findBoss(getData(token, "/api/v1/player/bosses"), "THE_CREW");
        assertThat(crew).isNotNull();
        assertThat(crew.path("requiredLevel").asInt()).isEqualTo(22);
        assertThat(crew.path("stages")).hasSize(3);
        assertThat(crew.path("stages").get(0).path("puzzleType").asText()).isEqualTo("WORK");
        assertThat(crew.path("stages").get(1).path("puzzleType").asText()).isEqualTo("TIMED");
        assertThat(crew.path("stages").get(2).path("puzzleType").asText()).isEqualTo("WORK");

        levelUpTo(email, 22);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_CREW"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Foreman's stages run work, logic, work at ELITE — and it can be beaten")
    void foremanUsesWorkLogicWork() throws Exception {
        String email = "boss_foreman@example.com";
        String token = signInNewPlayer("boss_foreman", email);

        JsonNode foreman = findBoss(getData(token, "/api/v1/player/bosses"), "THE_FOREMAN");
        assertThat(foreman).isNotNull();
        assertThat(foreman.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(foreman.path("stages")).hasSize(3);
        assertThat(foreman.path("stages").get(0).path("puzzleType").asText()).isEqualTo("WORK");
        assertThat(foreman.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(foreman.path("stages").get(2).path("puzzleType").asText()).isEqualTo("WORK");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_FOREMAN"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Proportion's stages run ratios, percentage, ratios — and it can be beaten")
    void proportionUsesRatiosPercentageRatios() throws Exception {
        String email = "boss_proportion@example.com";
        String token = signInNewPlayer("boss_proportion", email);

        JsonNode proportion = findBoss(getData(token, "/api/v1/player/bosses"), "THE_PROPORTION");
        assertThat(proportion).isNotNull();
        assertThat(proportion.path("requiredLevel").asInt()).isEqualTo(26);
        assertThat(proportion.path("stages")).hasSize(3);
        assertThat(proportion.path("stages").get(0).path("puzzleType").asText()).isEqualTo("RATIOS");
        assertThat(proportion.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PERCENTAGE");
        assertThat(proportion.path("stages").get(2).path("puzzleType").asText()).isEqualTo("RATIOS");

        levelUpTo(email, 26);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_PROPORTION"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Ratio's stages run ratios, sequence, ratios at ELITE — and it can be beaten")
    void ratioUsesRatiosSequenceRatios() throws Exception {
        String email = "boss_ratio@example.com";
        String token = signInNewPlayer("boss_ratio", email);

        JsonNode ratio = findBoss(getData(token, "/api/v1/player/bosses"), "THE_RATIO");
        assertThat(ratio).isNotNull();
        assertThat(ratio.path("requiredLevel").asInt()).isEqualTo(29);
        assertThat(ratio.path("stages")).hasSize(3);
        assertThat(ratio.path("stages").get(0).path("puzzleType").asText()).isEqualTo("RATIOS");
        assertThat(ratio.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(ratio.path("stages").get(2).path("puzzleType").asText()).isEqualTo("RATIOS");

        levelUpTo(email, 29);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_RATIO"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Ledger's stages run interest, percentage, interest — and it can be beaten")
    void ledgerUsesInterestPercentageInterest() throws Exception {
        String email = "boss_ledger@example.com";
        String token = signInNewPlayer("boss_ledger", email);

        JsonNode ledger = findBoss(getData(token, "/api/v1/player/bosses"), "THE_LEDGER");
        assertThat(ledger).isNotNull();
        assertThat(ledger.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(ledger.path("stages")).hasSize(3);
        assertThat(ledger.path("stages").get(0).path("puzzleType").asText()).isEqualTo("INTEREST");
        assertThat(ledger.path("stages").get(1).path("puzzleType").asText()).isEqualTo("PERCENTAGE");
        assertThat(ledger.path("stages").get(2).path("puzzleType").asText()).isEqualTo("INTEREST");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_LEDGER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Banker's stages run interest, statistics, interest at ELITE — and it can be beaten")
    void bankerUsesInterestStatisticsInterest() throws Exception {
        String email = "boss_banker@example.com";
        String token = signInNewPlayer("boss_banker", email);

        JsonNode banker = findBoss(getData(token, "/api/v1/player/bosses"), "THE_BANKER");
        assertThat(banker).isNotNull();
        assertThat(banker.path("requiredLevel").asInt()).isEqualTo(27);
        assertThat(banker.path("stages")).hasSize(3);
        assertThat(banker.path("stages").get(0).path("puzzleType").asText()).isEqualTo("INTEREST");
        assertThat(banker.path("stages").get(1).path("puzzleType").asText()).isEqualTo("STATISTICS");
        assertThat(banker.path("stages").get(2).path("puzzleType").asText()).isEqualTo("INTEREST");

        levelUpTo(email, 27);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_BANKER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Graph's stages run graph, logic, graph — and it can be beaten")
    void graphUsesGraphLogicGraph() throws Exception {
        String email = "boss_graph@example.com";
        String token = signInNewPlayer("boss_graph", email);

        JsonNode graph = findBoss(getData(token, "/api/v1/player/bosses"), "THE_GRAPH");
        assertThat(graph).isNotNull();
        assertThat(graph.path("requiredLevel").asInt()).isEqualTo(25);
        assertThat(graph.path("stages")).hasSize(3);
        assertThat(graph.path("stages").get(0).path("puzzleType").asText()).isEqualTo("GRAPH");
        assertThat(graph.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(graph.path("stages").get(2).path("puzzleType").asText()).isEqualTo("GRAPH");

        levelUpTo(email, 25);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_GRAPH"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Node's stages run graph, sequence, graph at ELITE — and it can be beaten")
    void nodeUsesGraphSequenceGraph() throws Exception {
        String email = "boss_node@example.com";
        String token = signInNewPlayer("boss_node", email);

        JsonNode node = findBoss(getData(token, "/api/v1/player/bosses"), "THE_NODE");
        assertThat(node).isNotNull();
        assertThat(node.path("requiredLevel").asInt()).isEqualTo(29);
        assertThat(node.path("stages")).hasSize(3);
        assertThat(node.path("stages").get(0).path("puzzleType").asText()).isEqualTo("GRAPH");
        assertThat(node.path("stages").get(1).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(node.path("stages").get(2).path("puzzleType").asText()).isEqualTo("GRAPH");

        levelUpTo(email, 29);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_NODE"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Threshold's stages run inequalities, logic, inequalities — and it can be beaten")
    void thresholdUsesInequalitiesLogicInequalities() throws Exception {
        String email = "boss_threshold@example.com";
        String token = signInNewPlayer("boss_threshold", email);

        JsonNode threshold = findBoss(getData(token, "/api/v1/player/bosses"), "THE_THRESHOLD");
        assertThat(threshold).isNotNull();
        assertThat(threshold.path("requiredLevel").asInt()).isEqualTo(24);
        assertThat(threshold.path("stages")).hasSize(3);
        assertThat(threshold.path("stages").get(0).path("puzzleType").asText()).isEqualTo("INEQUALITIES");
        assertThat(threshold.path("stages").get(1).path("puzzleType").asText()).isEqualTo("LOGIC");
        assertThat(threshold.path("stages").get(2).path("puzzleType").asText()).isEqualTo("INEQUALITIES");

        levelUpTo(email, 24);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_THRESHOLD"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Barrier's stages run inequalities, memory, inequalities at ELITE — and it can be beaten")
    void barrierUsesInequalitiesMemoryInequalities() throws Exception {
        String email = "boss_barrier@example.com";
        String token = signInNewPlayer("boss_barrier", email);

        JsonNode barrier = findBoss(getData(token, "/api/v1/player/bosses"), "THE_BARRIER");
        assertThat(barrier).isNotNull();
        assertThat(barrier.path("requiredLevel").asInt()).isEqualTo(28);
        assertThat(barrier.path("stages")).hasSize(3);
        assertThat(barrier.path("stages").get(0).path("puzzleType").asText()).isEqualTo("INEQUALITIES");
        assertThat(barrier.path("stages").get(1).path("puzzleType").asText()).isEqualTo("MEMORY");
        assertThat(barrier.path("stages").get(2).path("puzzleType").asText()).isEqualTo("INEQUALITIES");

        levelUpTo(email, 28);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_BARRIER"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("the Singularity's stages are all-ELITE classics — and it can be beaten")
    void singularityUsesEliteClassics() throws Exception {
        String email = "boss_singularity@example.com";
        String token = signInNewPlayer("boss_singularity", email);

        JsonNode singularity = findBoss(getData(token, "/api/v1/player/bosses"), "THE_SINGULARITY");
        assertThat(singularity).isNotNull();
        assertThat(singularity.path("requiredLevel").asInt()).isEqualTo(30);
        assertThat(singularity.path("stages")).hasSize(3);
        assertThat(singularity.path("stages").get(0).path("puzzleType").asText()).isEqualTo("SEQUENCE");
        assertThat(singularity.path("stages").get(1).path("puzzleType").asText()).isEqualTo("CIPHER");
        assertThat(singularity.path("stages").get(2).path("puzzleType").asText()).isEqualTo("LOGIC");

        levelUpTo(email, 30);
        setEnergy(email, 100);
        startBoss(token, bossId("THE_SINGULARITY"));
        JsonNode victory = defeatBoss(token, email, 3);
        assertThat(victory.path("status").asText()).isEqualTo("VICTORY");
    }

    @Test
    @DisplayName("404s when the player has no live encounter")
    void noEncounterIsNotFound() throws Exception {
        String token = signInNewPlayer("boss_none", "boss_none@example.com");

        mockMvc.perform(authGet("/api/v1/player/boss/encounter", token))
                .andExpect(status().isNotFound());
    }

    private static JsonNode findBoss(JsonNode bosses, String code) {
        for (JsonNode boss : bosses) {
            if (code.equals(boss.path("code").asText())) {
                return boss;
            }
        }
        return null;
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder post(
            String url) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url);
    }
}