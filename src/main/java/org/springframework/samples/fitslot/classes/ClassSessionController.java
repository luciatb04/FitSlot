package org.springframework.samples.fitslot.classes;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping({ "/api/v1/class-sessions", "/api/class-sessions" })
public class ClassSessionController {

    private final ClassSessionService classSessionService;
    private final ClassReservationService classReservationService;

    public ClassSessionController(
            ClassSessionService classSessionService,
            ClassReservationService classReservationService) {

        this.classSessionService = classSessionService;
        this.classReservationService = classReservationService;
    }

    @GetMapping
    public ResponseEntity<List<ClassSessionResponse>> getClassSessions(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        return ResponseEntity.ok(
                classSessionService.getClassSessionResponses(date));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassSessionResponse> getClassSession(
            @PathVariable Integer id) {
        try {
            return ResponseEntity.ok(
                    classSessionService.getClassSessionResponse(id));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    @PostMapping
    public ResponseEntity<ClassSessionResponse> createClassSession(
            @Valid @RequestBody CreateClassSessionRequest request) {

        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(
                    classSessionService.createClassSession(
                            request.name(),
                            request.date(),
                            request.startTime(),
                            request.endTime(),
                            request.room(),
                            request.maxCapacity(),
                            request.gymId()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @PutMapping("/{id}/schedule")
    public ResponseEntity<Void> updateSchedule(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateClassSessionRequest request) {

        try {
            classSessionService.updateClassSession(
                    id,
                    request.date(),
                    request.startTime(),
                    request.endTime(),
                    request.room());

            return ResponseEntity.noContent().build();

        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, ex.getMessage());

        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @PutMapping("/{id}/capacity")
    public ResponseEntity<ClassSessionResponse> updateCapacity(
            @PathVariable Integer id,
            @Valid @RequestBody UpdateClassCapacityRequest request) {

        try {
            return ResponseEntity.ok(
                    classSessionService.updateClassCapacity(
                            id, request.maxCapacity()));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, ex.getMessage());
        }
    }

    @PostMapping("/{id}/reservations")
    public ResponseEntity<ClassReservationResponse> bookClass(
            @PathVariable Integer id,
            Authentication authentication) {

        ClassReservation reservation = classReservationService.reserveClassForUser(
                authentication.getName(),
                id);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ClassReservationResponse.fromEntity(
                        reservation, id));
    }

    @DeleteMapping("/{id}/reservations")
    public ResponseEntity<ClassCancellationResponse> cancelBooking(
            @PathVariable Integer id,
            Authentication authentication) {

        return ResponseEntity.ok(
                classReservationService.cancelReservationForUser(
                        authentication.getName(),
                        id));
    }

    @GetMapping("/reservations/me")
    public ResponseEntity<List<ClassReservationResponse>> getMyReservations(
            Authentication authentication) {

        return ResponseEntity.ok(
                classReservationService.getMyReservations(
                        authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClassSession(
            @PathVariable Integer id) {

        try {
            classSessionService.deleteClassSession(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, ex.getMessage());
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, ex.getMessage());
        }
    }
}
