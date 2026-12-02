
package org.springframework.samples.fitslot.classes;

import java.time.LocalDateTime;

public record ClassReservationResponse(
        Integer id,
        Integer classSessionId,
        LocalDateTime reservationTime,
        ReservationStatus status,
        Integer waitingListPosition
) {

    public static ClassReservationResponse fromEntity(
            ClassReservation reservation,
            Integer sessionId,
            Integer waitingListPosition) {

        return new ClassReservationResponse(
                reservation.getId(),
                sessionId,
                reservation.getReservationTime(),
                reservation.getStatus(),
                waitingListPosition
        );
    }

    public static ClassReservationResponse fromEntity(
            ClassReservation reservation,
            Integer sessionId) {

        return fromEntity(reservation, sessionId, null);
    }
}
