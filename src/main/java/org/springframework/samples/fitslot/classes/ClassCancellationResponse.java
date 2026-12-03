package org.springframework.samples.fitslot.classes;

public record ClassCancellationResponse(
        Integer classSessionId,
        ReservationStatus status,
        boolean lateCancellation,
        boolean penaltyApplied,
        String message
) {
}