package com.cyberheist.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Phase 8 consumables: stacking purchases, instant effects read from the
 * catalogue, one-time consumption, and the milestone hooks.
 *
 * <p>The recurring theme is the shop's usual one, applied to use: the client
 * only ever says "use this owned row". The effect, its size and whether the
 * item is usable at all are catalogue facts the server reads itself.
 */
class ConsumableUseIntegrationTest extends IntegrationTestSupport {

    @org.springframework.beans.factory.annotation.Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    private JsonNode purchaseOk(String token, String code) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/shop/items/" + itemId(code) + "/purchase", token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    private UUID inventoryIdOf(String email, String code) {
        return inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId(code))
                .orElseThrow(() -> new IllegalStateException("not owned: " + code))
                .getId();
    }

    private JsonNode useOk(String token, UUID inventoryItemId) throws Exception {
        String body = mockMvc.perform(authPost("/api/v1/player/inventory/" + inventoryItemId + "/use", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    @Test
    @DisplayName("buying a stackable consumable again adds a unit instead of conflicting")
    void stackablePurchaseStacks() throws Exception {
        String email = "stack_buy@example.com";
        String token = signInNewPlayer("stack_buyer", email);
        setCoins(email, 1000);

        purchaseOk(token, "ENERGY_CELL");
        long afterFirst = profileOf(email).getCoins();
        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId("ENERGY_CELL"))
                .orElseThrow().getQuantity()).isEqualTo(1);

        purchaseOk(token, "ENERGY_CELL");

        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId("ENERGY_CELL"))
                .orElseThrow().getQuantity()).isEqualTo(2);
        // Each unit is charged at the catalogue price.
        assertThat(afterFirst - profileOf(email).getCoins()).isEqualTo(120);
    }

    @Test
    @DisplayName("energy consumable restores energy clamped to the maximum and consumes one unit")
    void energyRestoreClampsAndConsumes() throws Exception {
        String email = "energy_use@example.com";
        String token = signInNewPlayer("energy_user", email);
        setCoins(email, 1000);
        purchaseOk(token, "SMALL_ENERGY_CELL");
        purchaseOk(token, "SMALL_ENERGY_CELL");
        setEnergy(email, 90);

        JsonNode used = useOk(token, inventoryIdOf(email, "SMALL_ENERGY_CELL"));

        assertThat(used.at("/data/effectType").asText()).isEqualTo("ENERGY_RESTORE");
        assertThat(used.at("/data/effectValue").asInt()).isEqualTo(30);
        assertThat(used.at("/data/energy").asInt()).isEqualTo(100);
        assertThat(used.at("/data/quantityRemaining").asInt()).isEqualTo(1);
        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId("SMALL_ENERGY_CELL"))
                .orElseThrow().getQuantity()).isEqualTo(1);

        // Second (last) unit: the row is deleted at zero.
        JsonNode last = useOk(token, inventoryIdOf(email, "SMALL_ENERGY_CELL"));
        assertThat(last.at("/data/quantityRemaining").asInt()).isEqualTo(0);
        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId("SMALL_ENERGY_CELL")))
                .isEmpty();
        assertThat(profileOf(email).getConsumablesUsed()).isEqualTo(2);
    }

    @Test
    @DisplayName("XP consumable grants through the reward pipeline and unlocks the consumable milestone")
    void experienceConsumableGrantsAndCounts() throws Exception {
        String email = "xp_use@example.com";
        String token = signInNewPlayer("xp_user", email);
        setCoins(email, 1000);
        purchaseOk(token, "DATA_SPIKE");

        JsonNode used = useOk(token, inventoryIdOf(email, "DATA_SPIKE"));

        assertThat(used.at("/data/effectType").asText()).isEqualTo("EXPERIENCE_FLAT");
        assertThat(used.at("/data/experienceGranted").asLong()).isEqualTo(100);
        // Not exactly 2: the use runs a full milestone evaluation in-request,
        // so retroactive unlocks (FIRST_EQUIP for the starter item, FIRST_DAY
        // for the streak, FIRST_EARNINGS once their coins land) may also pay
        // into the same response depending on when they are first measured.
        // The consumable contract is the +100 and the level-up it guarantees.
        assertThat(used.at("/data/level").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(profileOf(email).getConsumablesUsed()).isEqualTo(1);

        // The derived achievement sees the lifetime counter immediately.
        String body = mockMvc.perform(authGet("/api/v1/player/achievements", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode achievements = objectMapper.readTree(body).at("/data");
        boolean firstConsumableUnlocked = false;
        for (JsonNode achievement : achievements) {
            if ("FIRST_CONSUMABLE".equals(achievement.at("/code").asText())) {
                firstConsumableUnlocked = achievement.at("/unlocked").asBoolean();
            }
        }
        assertThat(firstConsumableUnlocked).isTrue();
    }

    @Test
    @DisplayName("a non-consumable item cannot be used")
    void nonConsumableRejected() throws Exception {
        String email = "gear_use@example.com";
        String token = signInNewPlayer("gear_user", email);
        setCoins(email, 1000);
        purchaseOk(token, "BASIC_PROCESSOR");

        mockMvc.perform(authPost("/api/v1/player/inventory/" + inventoryIdOf(email, "BASIC_PROCESSOR") + "/use", token))
                .andExpect(status().isBadRequest());

        // And nothing was consumed.
        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(email), itemId("BASIC_PROCESSOR")))
                .isPresent();
    }

    @Test
    @DisplayName("another player's consumable cannot be used")
    void otherPlayersConsumableRejected() throws Exception {
        String ownerEmail = "owner_use@example.com";
        String ownerToken = signInNewPlayer("use_owner", ownerEmail);
        setCoins(ownerEmail, 1000);
        purchaseOk(ownerToken, "ENERGY_CELL");

        String intruderToken = signInNewPlayer("use_intruder", "intruder_use@example.com");
        mockMvc.perform(authPost("/api/v1/player/inventory/" + inventoryIdOf(ownerEmail, "ENERGY_CELL") + "/use",
                        intruderToken))
                .andExpect(status().isBadRequest());

        assertThat(inventoryRepository.findByUserIdAndItemId(userIdOf(ownerEmail), itemId("ENERGY_CELL"))
                .orElseThrow().getQuantity()).isEqualTo(1);
    }

    @Test
    @DisplayName("a materialised daily challenge may carry the consumables requirement")
    void materialisedDailyChallengeAcceptsConsumableRequirement() {
        // The per-date table has its own requirement CHECK (widened in V9);
        // prove a consumable objective can be materialised for a date. A
        // far-future date keeps this independent of the selector's picks.
        UUID definitionId = jdbcTemplate.queryForObject(
                "SELECT id FROM daily_challenge_definitions WHERE code = 'DAILY_CONSUMABLE_1'",
                UUID.class);
        jdbcTemplate.update(
                "INSERT INTO daily_challenges (id, challenge_date, code, definition_id, title, description, "
                        + "requirement_type, requirement_value, xp_reward, coin_reward) "
                        + "VALUES (?, DATE '2099-01-01', 'DAILY_CONSUMABLE_1', ?, 'Top Up', 'Use 1 consumable.', "
                        + "'CONSUMABLES_USED', 1, 50, 25)",
                UUID.randomUUID(), definitionId);

        Integer rows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM daily_challenges WHERE challenge_date = DATE '2099-01-01' "
                        + "AND requirement_type = 'CONSUMABLES_USED'",
                Integer.class);
        assertThat(rows).isEqualTo(1);

        jdbcTemplate.update("DELETE FROM daily_challenges WHERE challenge_date = DATE '2099-01-01'");
    }

    @Test
    @DisplayName("an exhausted stack cannot be used again")
    void exhaustedStackRejected() throws Exception {
        String email = "exhaust_use@example.com";
        String token = signInNewPlayer("exhaust_user", email);
        setCoins(email, 1000);
        purchaseOk(token, "ENERGY_CELL");
        UUID row = inventoryIdOf(email, "ENERGY_CELL");

        useOk(token, row);

        MvcResult again = mockMvc.perform(authPost("/api/v1/player/inventory/" + row + "/use", token))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertThat(again.getResponse().getContentAsString()).contains("not in your inventory");
    }
}
