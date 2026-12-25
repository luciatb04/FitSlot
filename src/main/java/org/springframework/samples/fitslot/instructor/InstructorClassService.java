package org.springframework.samples.fitslot.instructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.samples.fitslot.classes.ClassReservationRepository;
import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstructorClassService {

    private final InstructorRepository instructorRepository;
    private final ClassSessionRepository classSessionRepository;
    private final ClassReservationRepository classReservationRepository;
    private final UserService userService;

    public InstructorClassService(
            InstructorRepository instructorRepository,
            ClassSessionRepository classSessionRepository,
            ClassReservationRepository classReservationRepository,
            UserService userService) {
        this.instructorRepository = instructorRepository;
        this.classSessionRepository = classSessionRepository;
        this.classReservationRepository = classReservationRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<InstructorClassResponse> getMyClasses(
            LocalDate date,
            ClassSessionStatus status) {

        User currentUser = userService.findCurrentUser();
        Instructor instructor = instructorRepository
                .findInstructorByUser(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Instructor",
                        "User",
                        currentUser.getId()));

        List<ClassSession> sessions = date == null
                ? classSessionRepository
                        .findByInstructor_IdOrderByDateAscStartTimeAsc(
                                instructor.getId())
                : classSessionRepository
                        .findByInstructor_IdAndDateOrderByDateAscStartTimeAsc(
                                instructor.getId(),
                                date);

        LocalDateTime now = LocalDateTime.now();
        return sessions.stream()
                .filter(session -> status == null
                        || ClassSessionStatus.from(session, now) == status)
                .map(session -> toResponse(session, now))
                .toList();
    }

    private InstructorClassResponse toResponse(
            ClassSession session,
            LocalDateTime now) {

        return InstructorClassResponse.fromEntity(
                session,
                ClassSessionStatus.from(session, now),
                classReservationRepository.countByClassSession_IdAndStatus(
                        session.getId(),
                        ReservationStatus.CONFIRMED),
                classReservationRepository.countByClassSession_IdAndStatus(
                        session.getId(),
                        ReservationStatus.WAITING_LIST));
    }
}
