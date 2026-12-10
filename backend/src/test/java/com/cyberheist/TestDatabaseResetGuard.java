package com.cyberheist;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Fail-closed guard around the destructive PostgreSQL schema reset used by the
 * integration suite.
 *
 * <p>On H2 the database is fresh for every JVM, so the fixed usernames the
 * tests use are harmless. A PostgreSQL database outlives the JVM, and a second
 * run against the same one trips over the first run's accounts. When the
 * operator explicitly asks for it, this drops and recreates the {@code public}
 * schema before Spring creates the datasource, so Flyway migrates a clean slate.
 *
 * <p>The reset is strictly opt-in and only ever targets the disposable database
 * {@code heist_test}. It reads the same {@link Environment} Spring uses to build
 * the test datasource, so a separate variable cannot disagree with the
 * configuration that will actually be used. The effective URL must be the
 * canonical PostgreSQL JDBC form, name an explicitly approved loopback host and
 * port, and end in exactly {@code /heist_test}; the approved port must match and
 * must itself be explicitly set. The native PostgreSQL port 5432 is never
 * accepted, and no other port is assumed safe. Anything else - H2, an unset
 * flag, a differently named database, a non-loopback host, an unapproved port,
 * or a conflicting URL override - is refused loudly instead of guessed at.
 *
 * <p>Error messages name the offending setting or rule, never the URL or any
 * embedded credentials, and the reset log line contains only the database name.
 */
public final class TestDatabaseResetGuard
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    static final String RESET_FLAG = "HEIST_TEST_RESET_DB";
    static final String APPROVED_PORT_PROPERTY = "HEIST_TEST_RESET_DB_PORT";
    static final String URL_PROPERTY = "spring.datasource.url";
    static final String DATABASE_NAME = "heist_test";

    private static final String JDBC_PREFIX = "jdbc:postgresql://";
    private static final Set<String> LOOPBACK_HOSTS =
            Set.of("localhost", "127.0.0.1", "[::1]", "::1");
    private static final int NATIVE_POSTGRESQL_PORT = 5432;
    private static final List<String> URL_OVERRIDE_PROPERTIES = List.of(
            "SPRING_DATASOURCE_URL",
            "spring.datasource.hikari.jdbc-url",
            "spring.datasource.hikari.jdbcUrl",
            "spring.datasource.jdbc-url",
            "spring.datasource.jdbcUrl",
            "SPRING_DATASOURCE_HIKARI_JDBC_URL");

    private static boolean resetDone;

    private TestDatabaseResetGuard() {
    }

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        Environment environment = context.getEnvironment();
        ResetTarget target = validate(environment);
        if (target != null) {
            resetOnce(target, environment);
        }
    }

    /**
     * Validates the effective datasource before anything destructive happens.
     *
     * @return the approved reset target, or {@code null} when the operator has
     *         not opted in
     * @throws IllegalStateException when the opt-in is set but the effective
     *                               datasource is not the single approved target
     */
    static ResetTarget validate(Environment environment) {
        if (!"true".equalsIgnoreCase(environment.getProperty(RESET_FLAG))) {
            return null;
        }

        String url = environment.getProperty(URL_PROPERTY);
        if (url == null || url.isBlank()) {
            throw refusal(URL_PROPERTY + " is missing.");
        }

        rejectConflictingOverrides(environment, url);
        ResetTarget target = parse(url);
        requireApprovedPort(environment.getProperty(APPROVED_PORT_PROPERTY), target.port());
        return target;
    }

    private static void rejectConflictingOverrides(Environment environment, String effectiveUrl) {
        for (String property : URL_OVERRIDE_PROPERTIES) {
            String value = environment.getProperty(property);
            if (value != null && !value.isBlank() && !value.equals(effectiveUrl)) {
                throw refusal("Conflicting datasource URL override in " + property + ".");
            }
        }
    }

    private static ResetTarget parse(String url) {
        if (!url.equals(url.trim())) {
            throw refusal(URL_PROPERTY + " must not contain leading or trailing whitespace.");
        }
        if (!url.startsWith(JDBC_PREFIX)) {
            throw refusal(URL_PROPERTY + " must use the canonical PostgreSQL JDBC URL form.");
        }

        String remainder = url.substring(JDBC_PREFIX.length());
        if (remainder.isEmpty()) {
            throw refusal(URL_PROPERTY + " is missing its host, port and database.");
        }
        if (remainder.indexOf('@') >= 0) {
            throw refusal(URL_PROPERTY + " must not embed credentials.");
        }
        if (remainder.indexOf('?') >= 0 || remainder.indexOf('#') >= 0) {
            throw refusal(URL_PROPERTY + " must not include query parameters or fragments.");
        }

        URI uri;
        try {
            uri = URI.create("postgresql://" + remainder);
        } catch (IllegalArgumentException ex) {
            throw refusal(URL_PROPERTY + " is not a valid PostgreSQL JDBC URL.");
        }
        if (!"postgresql".equalsIgnoreCase(uri.getScheme())) {
            throw refusal(URL_PROPERTY + " must use the PostgreSQL JDBC scheme.");
        }
        if (uri.getRawUserInfo() != null) {
            throw refusal(URL_PROPERTY + " must not embed credentials.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw refusal(URL_PROPERTY + " must name an explicit host.");
        }
        if (!LOOPBACK_HOSTS.contains(host.toLowerCase(Locale.ROOT))) {
            throw refusal(URL_PROPERTY
                    + " host must be loopback: localhost, 127.0.0.1 or [::1].");
        }

        int port = uri.getPort();
        if (port == -1) {
            throw refusal(URL_PROPERTY + " must name an explicit port.");
        }
        if (port < 1 || port > 65_535) {
            throw refusal(URL_PROPERTY + " port is invalid.");
        }
        if (port == NATIVE_POSTGRESQL_PORT) {
            throw refusal(URL_PROPERTY + " must not target the native PostgreSQL port 5432.");
        }

        String path = uri.getRawPath();
        if (path == null || path.isEmpty() || path.equals("/")) {
            throw refusal(URL_PROPERTY + " must name the " + DATABASE_NAME + " database.");
        }
        if (!path.equals("/" + DATABASE_NAME)) {
            throw refusal(URL_PROPERTY + " database must be exactly " + DATABASE_NAME + ".");
        }

        return new ResetTarget(url, host, port, DATABASE_NAME);
    }

    private static void requireApprovedPort(String approvedPort, int urlPort) {
        if (approvedPort == null || approvedPort.isBlank()) {
            throw refusal(APPROVED_PORT_PROPERTY
                    + " is required and must name the approved test port.");
        }
        if (approvedPort.length() > 5
                || !approvedPort.chars().allMatch(Character::isDigit)) {
            throw refusal(APPROVED_PORT_PROPERTY + " must be a numeric port.");
        }

        int port;
        try {
            port = Integer.parseInt(approvedPort);
        } catch (NumberFormatException ex) {
            throw refusal(APPROVED_PORT_PROPERTY + " is not a valid port.");
        }
        if (port < 1 || port > 65_535) {
            throw refusal(APPROVED_PORT_PROPERTY + " is not a valid port.");
        }
        if (port == NATIVE_POSTGRESQL_PORT) {
            throw refusal(APPROVED_PORT_PROPERTY
                    + " must not approve the native PostgreSQL port 5432.");
        }
        if (port != urlPort) {
            throw refusal(APPROVED_PORT_PROPERTY
                    + " must match the port in " + URL_PROPERTY + ".");
        }
    }

    private static synchronized void resetOnce(ResetTarget target, Environment environment) {
        if (resetDone) {
            return;
        }

        String username = environment.getProperty("spring.datasource.username");
        String password = environment.getProperty("spring.datasource.password");
        try (Connection connection = DriverManager.getConnection(
                target.jdbcUrl(),
                username == null ? "" : username,
                password == null ? "" : password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA IF EXISTS public CASCADE");
            statement.execute("CREATE SCHEMA public");
            System.out.println("[IntegrationTestSupport] Reset the disposable PostgreSQL schema of '"
                    + target.database() + "' for a repeatable test run.");
            resetDone = true;
        } catch (SQLException ex) {
            throw new IllegalStateException(
                    "Unable to reset disposable test database " + target.database(), ex);
        }
    }

    private static IllegalStateException refusal(String detail) {
        return new IllegalStateException(
                "HEIST_TEST_RESET_DB safety guard: " + detail + " Refusing to reset.");
    }

    record ResetTarget(String jdbcUrl, String host, int port, String database) {
    }
}
