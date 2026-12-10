package com.cyberheist.security;

import com.cyberheist.IntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Actuator exposure rules: health is public for probes, but metrics and the
 * Prometheus scrape endpoint are operator data and require an ADMIN token.
 */
class ActuatorMetricsIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("metrics endpoint requires authentication")
    void metricsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("metrics endpoints are forbidden for a regular player")
    void metricsForbiddenForPlayer() throws Exception {
        String token = signInNewPlayer("metrics_player", "metrics_player@example.com");

        mockMvc.perform(get("/actuator/metrics").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/actuator/prometheus").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("metrics endpoints are available to an admin")
    void metricsAvailableToAdmin() throws Exception {
        String email = "metrics_admin@example.com";
        registerPlayer("metrics_admin", email);

        // Registration always creates PLAYERs; promotion is an operator action
        // done directly against the database, then a fresh login picks it up.
        jdbcTemplate.update("UPDATE users SET role = 'ADMIN' WHERE email = ?", email);
        String token = loginAndGetAccessToken(email, VALID_PASSWORD);

        mockMvc.perform(get("/actuator/metrics").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jvm.memory.used")));

        mockMvc.perform(get("/actuator/prometheus").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("jvm_memory_used_bytes")));
    }
}
