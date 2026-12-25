package org.springframework.samples.fitslot.classes;

import java.time.LocalDateTime;

public enum ClassSessionStatus {
    UPCOMING,
    IN_PROGRESS,
    COMPLETED;

    public static ClassSessionStatus from(
            ClassSession session,
            LocalDateTime currentDateTime) {

        LocalDateTime start = LocalDateTime.of(
                session.getDate(),
                session.getStartTime());
        LocalDateTime end = LocalDateTime.of(
                session.getDate(),
                session.getEndTime());

        if (currentDateTime.isBefore(start)) {
            return UPCOMING;
        }
        if (currentDateTime.isBefore(end)) {
            return IN_PROGRESS;
        }
        return COMPLETED;
    }
}
