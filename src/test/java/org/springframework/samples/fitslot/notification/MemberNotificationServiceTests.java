package org.springframework.samples.fitslot.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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

@ExtendWith(MockitoExtension.class)
class MemberNotificationServiceTests {

    @Mock
    private MemberNotificationRepository notificationRepository;

    @Mock
    private ClassReservationRepository reservationRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private UserService userService;

    private MemberNotificationService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-25T15:00:00Z"),
                ZoneOffset.UTC);
        service = new MemberNotificationService(
                notificationRepository,
                reservationRepository,
                memberRepository,
                userService,
                clock);
    }

    @Test
    void shouldPersistNotificationsForConfirmedAndWaitingReservations() {
        ClassSession session = classSession();
        Instructor previousInstructor = instructor("James", "Carter");
        Instructor newInstructor = instructor("Helen", "Leary");
        Member confirmedMember = member(1, "Ada", "Lovelace");
        Member waitingMember = member(2, "Grace", "Hopper");
        ClassReservation confirmed =
                reservation(51, confirmedMember, session, ReservationStatus.CONFIRMED);
        ClassReservation waiting =
                reservation(52, waitingMember, session, ReservationStatus.WAITING_LIST);
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        90, ReservationStatus.CONFIRMED))
                .thenReturn(List.of(confirmed));
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        90, ReservationStatus.WAITING_LIST))
                .thenReturn(List.of(waiting));

        service.notifyInstructorChanged(
                session,
                previousInstructor,
                newInstructor);

        org.mockito.ArgumentCaptor<Iterable<MemberNotification>> captor =
                org.mockito.ArgumentCaptor.forClass(Iterable.class);
        verify(notificationRepository).saveAll(captor.capture());
        List<MemberNotification> saved = toList(captor.getValue());

        assertEquals(2, saved.size());
        assertEquals(1, saved.get(0).getMember().getId());
        assertEquals(2, saved.get(1).getMember().getId());
        assertEquals("James Carter", saved.get(0).getPreviousInstructorName());
        assertEquals("Helen Leary", saved.get(0).getNewInstructorName());
        assertEquals(
                "The instructor for Yoga has changed from James Carter to Helen Leary.",
                saved.get(0).getMessage());
        assertEquals(
                LocalDateTime.of(2026, 12, 25, 15, 0),
                saved.get(0).getCreatedAt());
        assertEquals(saved.get(0).getMessage(), saved.get(1).getMessage());
    }

    @Test
    void shouldListNotificationsOnlyForCurrentMember() {
        User user = new User();
        user.setId(20);
        Member member = member(3, "Katherine", "Johnson");
        ClassSession session = classSession();
        MemberNotification notification = new MemberNotification();
        notification.setId(200);
        notification.setMember(member);
        notification.setClassSession(session);
        notification.setClassName("Yoga");
        notification.setClassDate(session.getDate());
        notification.setClassStartTime(session.getStartTime());
        notification.setPreviousInstructorName("James Carter");
        notification.setNewInstructorName("Helen Leary");
        notification.setMessage(
                "The instructor for Yoga has changed from James Carter to Helen Leary.");
        notification.setCreatedAt(
                LocalDateTime.of(2026, 12, 25, 15, 0));

        when(userService.findCurrentUser()).thenReturn(user);
        when(memberRepository.findByUser_Id(20))
                .thenReturn(Optional.of(member));
        when(notificationRepository
                .findByMember_IdOrderByCreatedAtDescIdDesc(3))
                .thenReturn(List.of(notification));

        List<MemberNotificationResponse> notifications =
                service.getMyNotifications();

        assertEquals(1, notifications.size());
        assertEquals(200, notifications.get(0).id());
        assertEquals(90, notifications.get(0).classSessionId());
        assertEquals("Yoga", notifications.get(0).className());
        assertEquals("James Carter", notifications.get(0).previousInstructorName());
        assertEquals("Helen Leary", notifications.get(0).newInstructorName());
        assertEquals("The instructor for Yoga has changed from James Carter to Helen Leary.",
                notifications.get(0).message());
        assertFalse(notifications.get(0).read());
        verify(memberRepository).findByUser_Id(20);
        verify(notificationRepository)
                .findByMember_IdOrderByCreatedAtDescIdDesc(3);
    }

    @Test
    void shouldNotCreateNotificationsWhenClassHasNoActiveBookings() {
        ClassSession session = classSession();
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        90, ReservationStatus.CONFIRMED))
                .thenReturn(List.of());
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        90, ReservationStatus.WAITING_LIST))
                .thenReturn(List.of());

        service.notifyInstructorChanged(
                session,
                instructor("James", "Carter"),
                instructor("Helen", "Leary"));

        org.mockito.Mockito.verifyNoInteractions(notificationRepository);
    }

    @Test
    void shouldNotifyOnlyActiveBookingsWhenClassIsCancelled() {
        ClassSession session = classSession();
        ClassReservation confirmed = reservation(
                51, member(1, "Ada", "Lovelace"), session,
                ReservationStatus.CONFIRMED);
        ClassReservation waiting = reservation(
                52, member(2, "Grace", "Hopper"), session,
                ReservationStatus.WAITING_LIST);
        ClassReservation cancelled = reservation(
                53, member(3, "Katherine", "Johnson"), session,
                ReservationStatus.CANCELLED);

        service.notifyClassCancelled(
                session,
                List.of(confirmed, waiting, cancelled));

        org.mockito.ArgumentCaptor<Iterable<MemberNotification>> captor =
                org.mockito.ArgumentCaptor.forClass(Iterable.class);
        verify(notificationRepository).saveAll(captor.capture());
        List<MemberNotification> saved = toList(captor.getValue());

        assertEquals(2, saved.size());
        assertEquals(1, saved.get(0).getMember().getId());
        assertEquals(2, saved.get(1).getMember().getId());
        assertEquals(
                "The class Yoga on 2027-01-03 at 10:00 has been cancelled.",
                saved.get(0).getMessage());
        assertEquals(
                LocalDateTime.of(2026, 12, 25, 15, 0),
                saved.get(0).getCreatedAt());
        assertNull(saved.get(0).getNewInstructorName());
    }

    @Test
    void shouldMarkCurrentMembersNotificationAsRead() {
        User user = new User();
        user.setId(20);
        Member member = member(3, "Katherine", "Johnson");
        MemberNotification notification = new MemberNotification();
        notification.setId(200);
        notification.setMember(member);

        when(userService.findCurrentUser()).thenReturn(user);
        when(memberRepository.findByUser_Id(20))
                .thenReturn(Optional.of(member));
        when(notificationRepository.findByIdAndMember_Id(200, 3))
                .thenReturn(Optional.of(notification));

        service.markAsRead(200);

        assertTrue(notification.isRead());
        verify(notificationRepository).save(notification);
    }

    @Test
    void shouldNotAllowMemberToMarkAnotherMembersNotificationAsRead() {
        User user = new User();
        user.setId(20);
        Member member = member(3, "Katherine", "Johnson");

        when(userService.findCurrentUser()).thenReturn(user);
        when(memberRepository.findByUser_Id(20))
                .thenReturn(Optional.of(member));
        when(notificationRepository.findByIdAndMember_Id(200, 3))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.markAsRead(200));

        verify(notificationRepository, never())
                .save(any(MemberNotification.class));
    }

    private ClassSession classSession() {
        ClassSession session = new ClassSession();
        session.setId(90);
        session.setName("Yoga");
        session.setDate(LocalDate.of(2027, 1, 3));
        session.setStartTime(LocalTime.of(10, 0));
        return session;
    }

    private Instructor instructor(String firstName, String lastName) {
        Instructor instructor = new Instructor();
        instructor.setFirstName(firstName);
        instructor.setLastName(lastName);
        return instructor;
    }

    private Member member(Integer id, String firstName, String lastName) {
        Member member = new Member();
        member.setId(id);
        member.setFirstName(firstName);
        member.setLastName(lastName);
        return member;
    }

    private ClassReservation reservation(
            Integer id,
            Member member,
            ClassSession session,
            ReservationStatus status) {
        ClassReservation reservation = new ClassReservation();
        reservation.setId(id);
        reservation.setMember(member);
        reservation.setClassSession(session);
        reservation.setReservationTime(
                LocalDateTime.of(2026, 12, 1, 10, 0));
        reservation.setStatus(status);
        return reservation;
    }

    private List<MemberNotification> toList(
            Iterable<MemberNotification> notifications) {
        List<MemberNotification> result = new java.util.ArrayList<>();
        notifications.forEach(result::add);
        return result;
    }
}
