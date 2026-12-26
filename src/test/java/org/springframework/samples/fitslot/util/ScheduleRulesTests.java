package org.springframework.samples.fitslot.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScheduleRulesTests {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 2, 12, 0);

    @ParameterizedTest
    @CsvSource({ "2026-11-02,12:01,13:00", "2026-11-03,08:00,20:00" })
    void acceptsFuturePeriodsWithinOpeningHours(LocalDate date, LocalTime start, LocalTime end) {
        assertDoesNotThrow(() -> ScheduleRules.requireBookablePeriod(date, start, end, NOW));
    }

    @ParameterizedTest
    @CsvSource({ "2026-11-01,10:00,11:00", "2026-11-02,12:00,13:00",
            "2026-11-03,07:59,09:00", "2026-11-03,19:00,20:01" })
    void rejectsPastPeriodsAndClosedHours(LocalDate date, LocalTime start, LocalTime end) {
        assertThrows(IllegalArgumentException.class,
                () -> ScheduleRules.requireBookablePeriod(date, start, end, NOW));
    }
}
