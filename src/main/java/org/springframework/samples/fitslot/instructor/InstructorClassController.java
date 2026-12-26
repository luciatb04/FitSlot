package org.springframework.samples.fitslot.instructor;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/instructors/me/classes")
public class InstructorClassController {

    private final InstructorClassService service;

    public InstructorClassController(InstructorClassService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<InstructorClassResponse>> getMyClasses(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) ClassSessionStatus status) {

        return ResponseEntity.ok(service.getMyClasses(date, status));
    }

    @GetMapping("/{classSessionId}/participants")
    public ResponseEntity<List<ClassParticipantResponse>> getClassParticipants(
            @PathVariable Integer classSessionId) {

        return ResponseEntity.ok(
                service.getClassParticipants(classSessionId));
    }

    @PostMapping("/{classSessionId}/cancel")
    public ResponseEntity<Void> cancelClass(
            @PathVariable Integer classSessionId) {
        service.cancelClass(classSessionId);
        return ResponseEntity.noContent().build();
    }
}
