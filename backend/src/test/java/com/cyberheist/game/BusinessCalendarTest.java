package com.cyberheist.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The business date is the server's decision, and this is the only place it is
 * made.
 *
 * <p>These are unit tests because the whole value of the class is that it turns a
 * clock plus a zone into a date predictably: a device clock or a client timezone
 * must never be able to move a daily boundary. A driven {@link Clock} makes the
 * boundary a fixed instant rather than something a test has to wait for.
 */
class BusinessCalendarTest {

    /** A moment late in the UTC day, so a zone shift changes the date. */
    private static final Instant LATE_UTC = Instant.parse("2026-01-15T23:30:00Z");

    private static BusinessCalendar at(Instant instant, String zone) {
        return new BusinessCalendar(Clock.fixed(instant, ZoneOffset.UTC), ZoneId.of(zone));
    }

    @Test
    @DisplayName("today is derived in the business zone, not the caller's")
    void todayUsesTheBusinessZone() {
        // The same instant is three different calendar days depending on the zone.
        assertThat(at(LATE_UTC, "UTC").today()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(at(LATE_UTC, "Asia/Tokyo").today()).isEqualTo(LocalDate.of(2026, 1, 16));
        assertThat(at(LATE_UTC, "America/Los_Angeles").today()).isEqualTo(LocalDate.of(2026, 1, 15));
    }

    @Test
    @DisplayName("the business day is a half-open window on the business zone")
    void dayWindowIsHalfOpenOnTheBusinessZone() {
        BusinessCalendar tokyo = at(LATE_UTC, "Asia/Tokyo");

        // Midnight in Tokyo is 15:00 UTC the previous day.
        assertThat(tokyo.startOfToday()).isEqualTo(Instant.parse("2026-01-15T15:00:00Z"));
        assertThat(tokyo.startOfTomorrow()).isEqualTo(Instant.parse("2026-01-16T15:00:00Z"));
        assertThat(tokyo.startOfTomorrow()).isAfter(tokyo.startOfToday());
    }

    @Test
    @DisplayName("an unresolvable zone falls back to UTC instead of failing to start")
    void unknownZoneFallsBackToUtc() {
        BusinessCalendar calendar = new BusinessCalendar(
                new GameProperties("Not/AZone", "test-key", 3, 10));

        assertThat(calendar.zone()).isEqualTo(ZoneId.of(GameProperties.FALLBACK_TIMEZONE));
        assertThat(calendar.today()).isEqualTo(LocalDate.now(ZoneOffset.UTC));
    }

    @Test
    @DisplayName("now() is the server clock, so a caller cannot wind it")
    void nowIsTheServerClock() {
        Instant fixed = Instant.parse("2026-02-01T10:00:00Z");
        assertThat(at(fixed, "UTC").now()).isEqualTo(fixed);
    }
}
