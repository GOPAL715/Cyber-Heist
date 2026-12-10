package com.cyberheist.shop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cyberheist.IntegrationTestSupport;
import com.cyberheist.bonus.PlayerBonusService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

/**
 * Phase 9 item sets: threshold bonuses are summed raw with equipment and
 * skills by {@link PlayerBonusService} and capped once, like every other
 * source. The assertions go through that service (the numbers the reward
 * paths actually apply) and through the loadout's set-progress view.
 */
class SetBonusIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private PlayerBonusService playerBonuses;

    private void buyAndEquip(String token, String code, String slot) throws Exception {
        String purchaseBody = mockMvc.perform(authPost("/api/v1/player/shop/items/" + itemId(code) + "/purchase", token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        UUID inventoryItemId = UUID.fromString(objectMapper.readTree(purchaseBody).at("/data/inventoryId").asText());

        mockMvc.perform(authPost("/api/v1/player/equipment/" + slot, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EquipPayload(inventoryItemId))))
                .andExpect(status().isOk());
    }

    private JsonNode scavengerProgress(String token) throws Exception {
        String body = mockMvc.perform(authGet("/api/v1/player/equipment", token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode set : objectMapper.readTree(body).at("/data/sets")) {
            if ("SCAVENGER".equals(set.at("/code").asText())) {
                return set;
            }
        }
        throw new IllegalStateException("SCAVENGER set missing from loadout");
    }

    @Test
    @DisplayName("three scavenger pieces add the set XP bonus on top of the pieces' own effects")
    void threePieceSetBonusApplies() throws Exception {
        String email = "set3@example.com";
        String token = signInNewPlayer("set_three", email);
        setCoins(email, 10_000);
        UUID userId = userIdOf(email);

        // The starter laptop is equipped at registration: one Scavenger piece,
        // no threshold met, and it grants mission speed rather than XP.
        assertThat(playerBonuses.bonusesFor(userId)).doesNotContainKey(ItemEffectType.EXPERIENCE_BONUS);

        buyAndEquip(token, "BASIC_PROCESSOR", "PROCESSOR");
        // Two pieces: still no threshold; XP is the processor's own +5%.
        assertThat(playerBonuses.bonusesFor(userId)).containsEntry(ItemEffectType.EXPERIENCE_BONUS, 5);

        buyAndEquip(token, "BASIC_FIREWALL", "SECURITY");
        // Three pieces: processor +5% plus the 3-piece set +5%.
        assertThat(playerBonuses.bonusesFor(userId)).containsEntry(ItemEffectType.EXPERIENCE_BONUS, 10);

        JsonNode scavenger = scavengerProgress(token);
        assertThat(scavenger.at("/equippedPieces").asInt()).isEqualTo(3);
        assertThat(scavenger.at("/totalPieces").asInt()).isEqualTo(5);
        assertThat(scavenger.at("/thresholds/0/piecesRequired").asInt()).isEqualTo(3);
        assertThat(scavenger.at("/thresholds/0/active").asBoolean()).isTrue();
        assertThat(scavenger.at("/thresholds/1/active").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("five pieces stack both thresholds cumulatively")
    void fivePieceUnavailableSetStacks() throws Exception {
        String email = "set5@example.com";
        String token = signInNewPlayer("set_five", email);
        setCoins(email, 10_000);
        UUID userId = userIdOf(email);

        buyAndEquip(token, "BASIC_PROCESSOR", "PROCESSOR");
        buyAndEquip(token, "BASIC_FIREWALL", "SECURITY");
        buyAndEquip(token, "SCAVENGED_ROUTER", "NETWORK");
        buyAndEquip(token, "DUCT_TAPE_SUITE", "SOFTWARE");

        // XP: processor own 5 + set 3pc 5 + set 5pc 5 = 15.
        // Coins: router own 5 + set 5pc 10 = 15.
        assertThat(playerBonuses.bonusesFor(userId))
                .containsEntry(ItemEffectType.EXPERIENCE_BONUS, 15)
                .containsEntry(ItemEffectType.COIN_BONUS, 15);

        JsonNode scavenger = scavengerProgress(token);
        assertThat(scavenger.at("/equippedPieces").asInt()).isEqualTo(5);
        assertThat(scavenger.at("/thresholds/1/active").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("pieces from different sets (or set-less items) grant no set bonus")
    void mixedLoadoutGrantsNoSetBonus() throws Exception {
        String email = "setmix@example.com";
        String token = signInNewPlayer("set_mixed", email);
        setCoins(email, 10_000);
        UUID userId = userIdOf(email);

        // Replacing the starter laptop breaks the Scavenger count entirely.
        buyAndEquip(token, "RECON_LAPTOP", "MAIN_DEVICE");
        buyAndEquip(token, "BASIC_PROCESSOR", "PROCESSOR");

        // Processor's own +5% XP only; the recon laptop grants coins, not XP.
        assertThat(playerBonuses.bonusesFor(userId))
                .containsEntry(ItemEffectType.EXPERIENCE_BONUS, 5)
                .containsEntry(ItemEffectType.COIN_BONUS, 8);
        assertThat(scavengerProgress(token).at("/equippedPieces").asInt()).isEqualTo(1);
    }
}
