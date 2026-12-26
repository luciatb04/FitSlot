package org.springframework.samples.fitslot.instructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.classes.ClassReservation;
import org.springframework.samples.fitslot.classes.ClassReservationRepository;
import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.notification.MemberNotificationService;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InstructorClassService {

    private final InstructorRepository instructorRepository;
    private final ClassSessionRepository classSessionRepository;
    private final ClassReservationRepository classReservationRepository;
    private final UserService userService;
    private final MemberNotificationService notificationService;

    public InstructorClassService(
            InstructorRepository instructorRepository,
            ClassSessionRepository classSessionRepository,
            ClassReservationRepository classReservationRepository,
            UserService userService,
            MemberNotificationService notificationService) {
        this.instructorRepository = instructorRepository;
        this.classSessionRepository = classSessionRepository;
        this.classReservationRepository = classReservationRepository;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public List<InstructorClassResponse> getMyClasses(
            LocalDate date,
            ClassSessionStatus status) {

        Instructor instructor = getCurrentInstructor();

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

    @Transactional(readOnly = true)
    public List<ClassParticipantResponse> getClassParticipants(
            Integer sessionId) {

        Instructor instructor = getCurrentInstructor();
        ClassSession session = classSessionRepository
                .findByIdAndInstructor_Id(sessionId, instructor.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Class session",
                        "ID",
                        sessionId));

        List<ClassReservation> confirmedReservations =
                classReservationRepository
                        .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                session.getId(),
                                ReservationStatus.CONFIRMED);

        List<ClassParticipantResponse> participants = new ArrayList<>(
                confirmedReservations.stream()
                        .map(reservation ->
                                ClassParticipantResponse.fromEntity(
                                        reservation,
                                        null))
                        .toList());

        List<ClassReservation> waitingListReservations =
                classReservationRepository
                        .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                session.getId(),
                                ReservationStatus.WAITING_LIST);

        for (int index = 0; index < waitingListReservations.size(); index++) {
            participants.add(ClassParticipantResponse.fromEntity(
                    waitingListReservations.get(index),
                    index + 1));
        }

        return List.copyOf(participants);
    }

    @Transactional
    public void cancelClass(Integer sessionId) {
        Instructor instructor = getCurrentInstructor();
        ClassSession session = classSessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Class session",
                        "ID",
                        sessionId));

        if (session.getInstructor() == null
                || !instructor.getId().equals(
                        session.getInstructor().getId())) {
            throw new ResourceNotFoundException(
                    "Class session",
                    "ID",
                    sessionId);
        }

        if (session.isCancelled()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Class session is already cancelled");
        }

        LocalDateTime start = LocalDateTime.of(
                session.getDate(),
                session.getStartTime());
        if (!LocalDateTime.now().isBefore(start)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A class that has already started cannot be cancelled");
        }

        List<ClassReservation> activeReservations = new ArrayList<>(
                classReservationRepository
                        .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                sessionId,
                                ReservationStatus.CONFIRMED));
        activeReservations.addAll(classReservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        sessionId,
                        ReservationStatus.WAITING_LIST));

        notificationService.notifyClassCancelled(
                session,
                activeReservations);

        activeReservations.forEach(reservation ->
                reservation.setStatus(ReservationStatus.CANCELLED));
        if (!activeReservations.isEmpty()) {
            classReservationRepository.saveAll(activeReservations);
        }

        session.setCancelled(true);
        classSessionRepository.save(session);
    }

    private Instructor getCurrentInstructor() {
        User currentUser = userService.findCurrentUser();
        return instructorRepository
                .findInstructorByUser(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Instructor",
                        "User",
                        currentUser.getId()));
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
