package org.springframework.samples.fitslot.instructor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.classes.Room;
import org.springframework.samples.fitslot.exceptions.ResourceNotFoundException;
import org.springframework.samples.fitslot.gym.Gym;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.notification.MemberNotificationService;
import org.springframework.samples.fitslot.user.User;
import org.springframework.samples.fitslot.user.UserService;

@ExtendWith(MockitoExtension.class)
class InstructorClassServiceTests {

    @Mock
    private InstructorRepository instructorRepository;

    @Mock
    private ClassSessionRepository classSessionRepository;

    @Mock
    private ClassReservationRepository classReservationRepository;

    @Mock
    private UserService userService;

    @Mock
    private MemberNotificationService notificationService;

    private InstructorClassService service;
    private Instructor instructor;
    private User currentUser;

    @BeforeEach
    void setUp() {
        service = new InstructorClassService(
                instructorRepository,
                classSessionRepository,
                classReservationRepository,
                userService,
                notificationService);
        currentUser = new User();
        currentUser.setId(24);
        instructor = new Instructor();
        instructor.setId(7);

        when(userService.findCurrentUser()).thenReturn(currentUser);
        when(instructorRepository.findInstructorByUser(24))
                .thenReturn(Optional.of(instructor));
    }

    @Test
    void shouldReturnOnlyCurrentInstructorsClassesForDateAndStatus() {
        LocalDate date = LocalDate.now().plusDays(1);
        ClassSession session = createSession(110, date);
        when(classSessionRepository
                .findByInstructor_IdAndDateOrderByDateAscStartTimeAsc(7, date))
                .thenReturn(List.of(session));
        when(classReservationRepository.countByClassSession_IdAndStatus(
                110, ReservationStatus.CONFIRMED))
                .thenReturn(4L);
        when(classReservationRepository.countByClassSession_IdAndStatus(
                110, ReservationStatus.WAITING_LIST))
                .thenReturn(2L);

        List<InstructorClassResponse> classes = service.getMyClasses(
                date,
                ClassSessionStatus.UPCOMING);

        assertEquals(1, classes.size());
        assertEquals(110, classes.get(0).id());
        assertEquals(ClassSessionStatus.UPCOMING, classes.get(0).status());
        assertEquals("Test Gym", classes.get(0).location().gymName());
        assertEquals("Test Address", classes.get(0).location().address());
        assertEquals(Room.CLASS_ROOM_1, classes.get(0).location().room());
        assertEquals(4, classes.get(0).confirmedBookings());
        assertEquals(2, classes.get(0).waitingListBookings());
        assertEquals(6, classes.get(0).availableSpots());
        verify(instructorRepository).findInstructorByUser(24);
    }

    @Test
    void shouldFilterCompletedClassesWhenDateIsNotProvided() {
        ClassSession session = createSession(111, LocalDate.now().minusDays(1));
        when(classSessionRepository
                .findByInstructor_IdOrderByDateAscStartTimeAsc(7))
                .thenReturn(List.of(session));

        List<InstructorClassResponse> classes = service.getMyClasses(
                null,
                ClassSessionStatus.COMPLETED);

        assertEquals(1, classes.size());
        assertEquals(ClassSessionStatus.COMPLETED, classes.get(0).status());
        verify(classSessionRepository)
                .findByInstructor_IdOrderByDateAscStartTimeAsc(7);
    }

    @Test
    void shouldReturnConfirmedAndWaitingListMembersForOwnedClass() {
        ClassSession session = createSession(112, LocalDate.now().plusDays(1));
        Member confirmedMember = new Member();
        confirmedMember.setId(31);
        confirmedMember.setFirstName("Ada");
        confirmedMember.setLastName("Lovelace");
        ClassReservation confirmedReservation = new ClassReservation();
        confirmedReservation.setId(501);
        confirmedReservation.setMember(confirmedMember);
        confirmedReservation.setClassSession(session);
        confirmedReservation.setReservationTime(
                LocalDateTime.of(2026, 12, 1, 9, 30));
        confirmedReservation.setStatus(ReservationStatus.CONFIRMED);
        Member waitingMember = new Member();
        waitingMember.setId(32);
        waitingMember.setFirstName("Grace");
        waitingMember.setLastName("Hopper");
        ClassReservation waitingReservation = new ClassReservation();
        waitingReservation.setId(502);
        waitingReservation.setMember(waitingMember);
        waitingReservation.setClassSession(session);
        waitingReservation.setReservationTime(
                LocalDateTime.of(2026, 12, 1, 9, 45));
        waitingReservation.setStatus(ReservationStatus.WAITING_LIST);
        when(classSessionRepository.findByIdAndInstructor_Id(112, 7))
                .thenReturn(Optional.of(session));
        when(classReservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        112,
                        ReservationStatus.CONFIRMED))
                .thenReturn(List.of(confirmedReservation));
        when(classReservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        112,
                        ReservationStatus.WAITING_LIST))
                .thenReturn(List.of(waitingReservation));

        List<ClassParticipantResponse> participants =
                service.getClassParticipants(112);

        assertEquals(2, participants.size());
        assertEquals(501, participants.get(0).reservationId());
        assertEquals(31, participants.get(0).memberId());
        assertEquals("Ada", participants.get(0).firstName());
        assertEquals("Lovelace", participants.get(0).lastName());
        assertEquals(ReservationStatus.CONFIRMED, participants.get(0).status());
        assertNull(participants.get(0).waitingListPosition());
        assertEquals(502, participants.get(1).reservationId());
        assertEquals("Grace", participants.get(1).firstName());
        assertEquals(ReservationStatus.WAITING_LIST, participants.get(1).status());
        assertEquals(1, participants.get(1).waitingListPosition());
        verify(classSessionRepository).findByIdAndInstructor_Id(112, 7);
        verify(classReservationRepository)
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        112,
                        ReservationStatus.CONFIRMED);
        verify(classReservationRepository)
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        112,
                        ReservationStatus.WAITING_LIST);
    }

    @Test
    void shouldNotReturnParticipantsForAClassNotAssignedToInstructor() {
        when(classSessionRepository.findByIdAndInstructor_Id(999, 7))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.getClassParticipants(999));

        verifyNoInteractions(classReservationRepository);
    }

    @Test
    void shouldCancelOwnedClassAndNotifyItsActiveReservations() {
        ClassSession session = createSession(113, LocalDate.now().plusDays(1));
        Member confirmedMember = new Member();
        confirmedMember.setId(41);
        ClassReservation confirmed = createReservation(
                session, confirmedMember, ReservationStatus.CONFIRMED);
        Member waitingMember = new Member();
        waitingMember.setId(42);
        ClassReservation waiting = createReservation(
                session, waitingMember, ReservationStatus.WAITING_LIST);
        when(classSessionRepository.findByIdForUpdate(113))
                .thenReturn(Optional.of(session));
        when(classReservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        113, ReservationStatus.CONFIRMED))
                .thenReturn(List.of(confirmed));
        when(classReservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        113, ReservationStatus.WAITING_LIST))
                .thenReturn(List.of(waiting));

        service.cancelClass(113);

        assertEquals(ReservationStatus.CANCELLED, confirmed.getStatus());
        assertEquals(ReservationStatus.CANCELLED, waiting.getStatus());
        org.mockito.Mockito.verify(notificationService)
                .notifyClassCancelled(session, List.of(confirmed, waiting));
        verify(classReservationRepository).saveAll(List.of(confirmed, waiting));
        verify(classSessionRepository).save(session);
        assertEquals(ClassSessionStatus.CANCELLED,
                ClassSessionStatus.from(session, LocalDateTime.now()));
    }

    @Test
    void shouldNotCancelClassAssignedToAnotherInstructor() {
        Instructor otherInstructor = new Instructor();
        otherInstructor.setId(8);
        ClassSession session = createSession(114, LocalDate.now().plusDays(1));
        session.setInstructor(otherInstructor);
        when(classSessionRepository.findByIdForUpdate(114))
                .thenReturn(Optional.of(session));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.cancelClass(114));

        verifyNoInteractions(classReservationRepository, notificationService);
    }

    private ClassReservation createReservation(
            ClassSession session,
            Member member,
            ReservationStatus status) {
        ClassReservation reservation = new ClassReservation();
        reservation.setMember(member);
        reservation.setClassSession(session);
        reservation.setStatus(status);
        reservation.setReservationTime(LocalDateTime.now());
        return reservation;
    }

    private ClassSession createSession(Integer id, LocalDate date) {
        Gym gym = new Gym();
        gym.setName("Test Gym");
        gym.setAddress("Test Address");

        ClassSession session = new ClassSession();
        session.setId(id);
        session.setName("Yoga");
        session.setDate(date);
        session.setStartTime(LocalTime.of(10, 0));
        session.setEndTime(LocalTime.of(11, 0));
        session.setRoom(Room.CLASS_ROOM_1);
        session.setMaxCapacity(10);
        session.setGym(gym);
        session.setInstructor(instructor);
        return session;
    }
}
