package org.springframework.samples.fitslot.instructor;

import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;

public record InstructorClassResponse(
        Integer id,
        String name,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        ClassLocationResponse location,
        ClassSessionStatus status,
        Integer capacity,
        long confirmedBookings,
        long waitingListBookings,
        int availableSpots) {

    public static InstructorClassResponse fromEntity(
            ClassSession session,
            ClassSessionStatus status,
            long confirmedBookings,
            long waitingListBookings) {

        int availableSpots = (int) Math.max(
                0L,
                (long) session.getMaxCapacity() - confirmedBookings);

        return new InstructorClassResponse(
                session.getId(),
                session.getName(),
                session.getDate(),
                session.getStartTime(),
                session.getEndTime(),
                new ClassLocationResponse(
                        session.getGym().getName(),
                        session.getGym().getAddress(),
                        session.getRoom()),
                status,
                session.getMaxCapacity(),
                confirmedBookings,
                waitingListBookings,
                availableSpots);
    }
}
