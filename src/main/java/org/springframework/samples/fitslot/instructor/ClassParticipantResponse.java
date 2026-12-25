package org.springframework.samples.fitslot.instructor;

import java.time.LocalDateTime;

import org.springframework.samples.fitslot.classes.ClassReservation;
import org.springframework.samples.fitslot.classes.ReservationStatus;

public record ClassParticipantResponse(
        Integer reservationId,
        Integer memberId,
        String firstName,
        String lastName,
        LocalDateTime reservationTime,
        ReservationStatus status,
        Integer waitingListPosition) {

    public static ClassParticipantResponse fromEntity(
            ClassReservation reservation,
            Integer waitingListPosition) {
        return new ClassParticipantResponse(
                reservation.getId(),
                reservation.getMember().getId(),
                reservation.getMember().getFirstName(),
                reservation.getMember().getLastName(),
                reservation.getReservationTime(),
                reservation.getStatus(),
                waitingListPosition);
    }
}
