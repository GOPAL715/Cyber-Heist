package com.cyberheist;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.env.MockEnvironment;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * DB-free tests for {@link TestDatabaseResetGuard}. They exercise the guard
 * against a {@link MockEnvironment}, so no application context, datasource or
 * PostgreSQL connection is ever created.
 */
class TestDatabaseResetGuardTest {

    private static final String SAFE_URL = "jdbc:postgresql://localhost:5433/heist_test";
    private static final String SAFE_PORT = "5433";

    @Test
    @DisplayName("does nothing when the reset opt-in is absent")
    void doesNothingWithoutOptIn() {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty(TestDatabaseResetGuard.URL_PROPERTY,
                "jdbc:postgresql://db.example.com:5432/cyberheist");

        assertThat(TestDatabaseResetGuard.validate(environment)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"false", "1", "yes", " true "})
    @DisplayName("does nothing unless the reset opt-in is exactly true")
    void doesNothingForNonTrueOptIn(String flag) {
        MockEnvironment environment = optedIn(SAFE_URL, SAFE_PORT);
        environment.setProperty(TestDatabaseResetGuard.RESET_FLAG, flag);

        assertThat(TestDatabaseResetGuard.validate(environment)).isNull();
    }

    @Test
    @DisplayName("accepts the exact heist_test database on an approved loopback port")
    void acceptsTheApprovedTarget() {
        TestDatabaseResetGuard.ResetTarget target =
                TestDatabaseResetGuard.validate(optedIn(SAFE_URL, SAFE_PORT));

        assertThat(target).isNotNull();
        assertThat(target.jdbcUrl()).isEqualTo(SAFE_URL);
        assertThat(target.host()).isEqualTo("localhost");
        assertThat(target.port()).isEqualTo(5433);
        assertThat(target.database()).isEqualTo(TestDatabaseResetGuard.DATABASE_NAME);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://localhost:5433/heist_test",
            "jdbc:postgresql://127.0.0.1:5433/heist_test",
            "jdbc:postgresql://[::1]:5433/heist_test"
    })
    @DisplayName("accepts only the documented loopback host forms")
    void acceptsLoopbackHosts(String url) {
        assertThat(TestDatabaseResetGuard.validate(optedIn(url, SAFE_PORT))).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "jdbc:postgresql://localhost:5433/heist_test_backup",
            "jdbc:postgresql://localhost:5433/heist_test2",
            "jdbc:postgresql://localhost:5433/heist_test-archive",
            "jdbc:postgresql://localhost:5433/heist_test_extra",
            "jdbc:postgresql://localhost:5433/cyberheist",
            "jdbc:postgresql://localhost:5433/HEIST_TEST",
            "jdbc:postgresql://localhost:5433/heist%5Ftest"
    })
    @DisplayName("rejects every database name other than exactly heist_test")
    void rejectsOtherDatabaseNames(String url) {
        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(url, SAFE_PORT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exactly " + TestDatabaseResetGuard.DATABASE_NAME);
    }

    @Test
    @DisplayName("rejects the native PostgreSQL port 5432 even when explicitly approved")
    void rejectsNativePostgresPort() {
        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(
                optedIn("jdbc:postgresql://localhost:5432/heist_test", "5432")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("5432");

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(SAFE_URL, "5432")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("5432");
    }

    @Test
    @DisplayName("requires a matching, explicitly approved port")
    void requiresExplicitlyApprovedPort() {
        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(SAFE_URL, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TestDatabaseResetGuard.APPROVED_PORT_PROPERTY);

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(SAFE_URL, "5434")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must match");

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(
                optedIn("jdbc:postgresql://localhost:5434/heist_test", SAFE_PORT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must match");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "0", "70000", "+5433", "5433 "})
    @DisplayName("rejects malformed or out-of-range port approvals")
    void rejectsInvalidPortApprovals(String port) {
        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(SAFE_URL, port)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(TestDatabaseResetGuard.APPROVED_PORT_PROPERTY);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "db.example.com",
            "10.0.0.1",
            "127.0.0.2",
            "0.0.0.0",
            "[::2]"
    })
    @DisplayName("rejects non-loopback hosts")
    void rejectsNonLoopbackHosts(String host) {
        String url = "jdbc:postgresql://" + host + ":5433/heist_test";

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(url, SAFE_PORT)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("loopback");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedUrls")
    @DisplayName("rejects missing, malformed and unsupported URLs")
    void rejectsMalformedUrls(String label, String url) {
        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(optedIn(url, SAFE_PORT)))
                .as(label)
                .isInstanceOf(IllegalStateException.class);
    }

    static Stream<Arguments> malformedUrls() {
        return Stream.of(
                arguments("missing URL", null),
                arguments("blank URL", "   "),
                arguments("wrong scheme", "postgresql://localhost:5433/heist_test"),
                arguments("H2 URL", "jdbc:h2:mem:cyberheist"),
                arguments("missing host", "jdbc:postgresql:///heist_test"),
                arguments("missing port", "jdbc:postgresql://localhost/heist_test"),
                arguments("missing database", "jdbc:postgresql://localhost:5433"),
                arguments("empty database", "jdbc:postgresql://localhost:5433/"),
                arguments("extra path", "jdbc:postgresql://localhost:5433/heist_test/extra"),
                arguments("query string",
                        "jdbc:postgresql://localhost:5433/heist_test?sslmode=disable"),
                arguments("fragment", "jdbc:postgresql://localhost:5433/heist_test#fragment"),
                arguments("malformed port", "jdbc:postgresql://localhost:not-a-port/heist_test"),
                arguments("leading whitespace", " " + SAFE_URL),
                arguments("trailing whitespace", SAFE_URL + " "),
                arguments("embedded credentials",
                        "jdbc:postgresql://user:secret@localhost:5433/heist_test")
        );
    }

    @Test
    @DisplayName("rejects a conflicting Spring datasource URL override")
    void rejectsConflictingSpringDatasourceUrl() {
        MockEnvironment environment = optedIn(SAFE_URL, SAFE_PORT);
        environment.setProperty("SPRING_DATASOURCE_URL",
                "jdbc:postgresql://localhost:5433/heist_test_backup");

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("SPRING_DATASOURCE_URL")
                .hasMessageNotContaining("heist_test_backup");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "spring.datasource.hikari.jdbc-url",
            "spring.datasource.hikari.jdbcUrl",
            "spring.datasource.jdbc-url",
            "spring.datasource.jdbcUrl",
            "SPRING_DATASOURCE_HIKARI_JDBC_URL"
    })
    @DisplayName("rejects a conflicting pool-level URL override")
    void rejectsConflictingPoolUrlOverride(String property) {
        MockEnvironment environment = optedIn(SAFE_URL, SAFE_PORT);
        environment.setProperty(property,
                "jdbc:postgresql://localhost:5433/heist_test_backup");

        assertThatThrownBy(() -> TestDatabaseResetGuard.validate(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(property)
                .hasMessageNotContaining("heist_test_backup");
    }

    @Test
    @DisplayName("accepts overrides that agree with the effective URL")
    void acceptsMatchingOverrides() {
        MockEnvironment environment = optedIn(SAFE_URL, SAFE_PORT);
        environment.setProperty("SPRING_DATASOURCE_URL", SAFE_URL);
        environment.setProperty("spring.datasource.hikari.jdbc-url", SAFE_URL);

        assertThat(TestDatabaseResetGuard.validate(environment)).isNotNull();
    }

    @Test
    @DisplayName("never repeats credentials or a complete JDBC URL in an error")
    void neverLeaksCredentialsOrCompleteUrl() {
        String credentialsUrl =
                "jdbc:postgresql://alice:s3cret@localhost:5433/heist_test";
        String remoteUrl = "jdbc:postgresql://db.example.com:5433/heist_test";

        assertSafeMessage(credentialsUrl, "alice", "s3cret");
        assertSafeMessage(remoteUrl, "db.example.com");
    }

    private static void assertSafeMessage(String url, String... forbiddenFragments) {
        try {
            TestDatabaseResetGuard.validate(optedIn(url, SAFE_PORT));
            fail("expected the guard to reject the unsafe URL");
        } catch (IllegalStateException ex) {
            String message = ex.getMessage();
            assertThat(message)
                    .doesNotContain(url)
                    .doesNotContain("jdbc:postgresql://")
                    .doesNotContain("password");
            assertThat(message).doesNotContain(forbiddenFragments);
        }
    }

    private static MockEnvironment optedIn(String url, String port) {
        MockEnvironment environment = new MockEnvironment();
        environment.setProperty(TestDatabaseResetGuard.RESET_FLAG, "true");
        if (url != null) {
            environment.setProperty(TestDatabaseResetGuard.URL_PROPERTY, url);
        }
        if (port != null) {
            environment.setProperty(TestDatabaseResetGuard.APPROVED_PORT_PROPERTY, port);
        }
        return environment;
    }
}
