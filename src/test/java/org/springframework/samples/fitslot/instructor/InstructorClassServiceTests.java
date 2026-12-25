package org.springframework.samples.fitslot.instructor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.samples.fitslot.classes.ClassReservationRepository;
import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.ClassSessionStatus;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.classes.Room;
import org.springframework.samples.fitslot.gym.Gym;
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

    private InstructorClassService service;
    private Instructor instructor;
    private User currentUser;

    @BeforeEach
    void setUp() {
        service = new InstructorClassService(
                instructorRepository,
                classSessionRepository,
                classReservationRepository,
                userService);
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
