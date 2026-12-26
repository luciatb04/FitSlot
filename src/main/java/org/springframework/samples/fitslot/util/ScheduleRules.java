package org.springframework.samples.fitslot.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Rules shared by everything that is scheduled at the gym. */
public final class ScheduleRules {

    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSING_TIME = LocalTime.of(20, 0);

    private ScheduleRules() {
    }

    public static boolean isWithinOpeningHours(LocalTime start, LocalTime end) {
        return !start.isBefore(OPENING_TIME) && !end.isAfter(CLOSING_TIME);
    }

    public static void requireBookablePeriod(
            LocalDate date, LocalTime start, LocalTime end, LocalDateTime now) {
        if (!isWithinOpeningHours(start, end)) {
            throw new IllegalArgumentException(
                    "The gym is only open from " + OPENING_TIME + " to " + CLOSING_TIME);
        }
        requireNotStarted(date, start, now);
    }

    public static void requireNotStarted(LocalDate date, LocalTime start, LocalDateTime now) {
        if (!LocalDateTime.of(date, start).isAfter(now)) {
            throw new IllegalArgumentException("The date and time must be in the future");
        }
    }
}
