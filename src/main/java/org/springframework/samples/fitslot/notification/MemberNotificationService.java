package org.springframework.samples.fitslot.notification;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.samples.fitslot.classes.ClassReservation;
import org.springframework.samples.fitslot.classes.ClassReservationRepository;
import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.instructor.Instructor;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberNotificationService {

    private final MemberNotificationRepository notificationRepository;
    private final ClassReservationRepository reservationRepository;
    private final MemberRepository memberRepository;
    private final UserService userService;
    private final Clock clock;

    public MemberNotificationService(
            MemberNotificationRepository notificationRepository,
            ClassReservationRepository reservationRepository,
            MemberRepository memberRepository,
            UserService userService,
            Clock clock) {
        this.notificationRepository = notificationRepository;
        this.reservationRepository = reservationRepository;
        this.memberRepository = memberRepository;
        this.userService = userService;
        this.clock = clock;
    }

    @Transactional
    public void notifyInstructorChanged(
            ClassSession session,
            Instructor previousInstructor,
            Instructor newInstructor) {

        List<ClassReservation> activeReservations =
                findActiveReservations(session.getId());

        if (activeReservations.isEmpty()) {
            return;
        }

        String previousName = instructorName(previousInstructor);
        String newName = instructorName(newInstructor);
        String message = createInstructorChangeMessage(
                session.getName(),
                previousName,
                newName);
        LocalDateTime createdAt = LocalDateTime.now(clock);

        List<MemberNotification> notifications = activeReservations.stream()
                .map(reservation -> createNotification(
                        reservation,
                        session,
                        previousName,
                        newName,
                        message,
                        createdAt))
                .toList();

        notificationRepository.saveAll(notifications);
    }

    @Transactional
    public void notifyClassCancelled(
            ClassSession session,
            List<ClassReservation> activeReservations) {

        if (activeReservations.isEmpty()) {
            return;
        }

        String message = "The class " + session.getName() + " on "
                + session.getDate() + " at " + session.getStartTime()
                + " has been cancelled.";
        LocalDateTime createdAt = LocalDateTime.now(clock);

        List<MemberNotification> notifications = activeReservations.stream()
                .filter(reservation ->
                        reservation.getStatus() == ReservationStatus.CONFIRMED
                                || reservation.getStatus()
                                        == ReservationStatus.WAITING_LIST)
                .map(reservation -> createNotification(
                        reservation,
                        session,
                        null,
                        null,
                        message,
                        createdAt))
                .toList();

        if (!notifications.isEmpty()) {
            notificationRepository.saveAll(notifications);
        }
    }

    private List<ClassReservation> findActiveReservations(
            Integer sessionId) {
        List<ClassReservation> activeReservations = new ArrayList<>(
                reservationRepository
                        .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                sessionId,
                                ReservationStatus.CONFIRMED));
        activeReservations.addAll(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        sessionId,
                        ReservationStatus.WAITING_LIST));
        return activeReservations;
    }

    @Transactional(readOnly = true)
    public List<MemberNotificationResponse> getMyNotifications() {
        Member member = getCurrentMember();

        return notificationRepository
                .findByMember_IdOrderByCreatedAtDescIdDesc(member.getId())
                .stream()
                .map(MemberNotificationResponse::fromEntity)
                .toList();
    }

    @Transactional
    public void markAsRead(Integer notificationId) {
        Member member = getCurrentMember();
        MemberNotification notification = notificationRepository
                .findByIdAndMember_Id(notificationId, member.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Notification",
                        "ID",
                        notificationId));

        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }
    }

    private Member getCurrentMember() {
        User currentUser = userService.findCurrentUser();
        return memberRepository.findByUser_Id(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Member",
                        "User",
                        currentUser.getId()));
    }

    private MemberNotification createNotification(
            ClassReservation reservation,
            ClassSession session,
            String previousName,
            String newName,
            String message,
            LocalDateTime createdAt) {

        MemberNotification notification = new MemberNotification();
        notification.setMember(reservation.getMember());
        notification.setClassSession(session);
        notification.setClassName(session.getName());
        notification.setClassDate(session.getDate());
        notification.setClassStartTime(session.getStartTime());
        notification.setPreviousInstructorName(previousName);
        notification.setNewInstructorName(newName);
        notification.setMessage(message);
        notification.setCreatedAt(createdAt);
        return notification;
    }

    private String instructorName(Instructor instructor) {
        return instructor == null
                ? null
                : instructor.getFirstName() + " " + instructor.getLastName();
    }

    private String createInstructorChangeMessage(
            String className,
            String previousName,
            String newName) {

        if (previousName == null) {
            return newName + " has been assigned to " + className + ".";
        }

        return "The instructor for " + className + " has changed from "
                + previousName + " to " + newName + ".";
    }
}
