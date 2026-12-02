package org.springframework.samples.fitslot.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.access.AccessService;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.membership.ServiceType;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ClassReservationServiceTests {

    @Mock
    private ClassReservationRepository reservationRepository;

    @Mock
    private ClassSessionRepository sessionRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private AccessService accessService;

    @InjectMocks
    private ClassReservationService service;

    private ClassSession session;
    private Member member;

    @BeforeEach
    void setUp() {
        session = new ClassSession();
        session.setId(101);
        session.setMaxCapacity(1);
        session.setDate(LocalDate.of(2026, 12, 3));
        session.setStartTime(LocalTime.of(10, 0));

        member = new Member();
        member.setId(12);
    }

    @Test
    void shouldPutNewReservationOnWaitingListWhenCapacityIsFull() {
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));
        when(memberRepository.findById(12)).thenReturn(Optional.of(member));
        when(reservationRepository.findByMember_IdAndClassSession_Id(12, 101))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByClassSession_IdAndStatus(
                101, ReservationStatus.CONFIRMED))
                .thenReturn(1L, 1L);
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAsc(
                        101, ReservationStatus.WAITING_LIST))
                .thenReturn(List.of());
        when(reservationRepository.save(any(ClassReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClassReservation reservation = service.reserveClass(12, 101);

        assertEquals(ReservationStatus.WAITING_LIST, reservation.getStatus());
        verify(accessService).validateAccessForBooking(
                12,
                ServiceType.CLASSES,
                LocalDateTime.of(
                        LocalDate.of(2026, 12, 3),
                        LocalTime.of(10, 0)));
        verify(reservationRepository, never()).save(argThat(saved ->
                saved.getStatus() == ReservationStatus.CONFIRMED));
    }

    @Test
    void shouldConfirmReservationWhenCapacityIsAvailable() {
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));
        when(memberRepository.findById(12)).thenReturn(Optional.of(member));
        when(reservationRepository.findByMember_IdAndClassSession_Id(12, 101))
                .thenReturn(Optional.empty());
        when(reservationRepository.countByClassSession_IdAndStatus(
                101, ReservationStatus.CONFIRMED))
                .thenReturn(0L, 0L);
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAsc(
                        101, ReservationStatus.WAITING_LIST))
                .thenReturn(List.of());
        when(reservationRepository.save(any(ClassReservation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ClassReservation reservation = service.reserveClass(12, 101);

        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        verify(accessService).validateAccessForBooking(
                12,
                ServiceType.CLASSES,
                LocalDateTime.of(
                        LocalDate.of(2026, 12, 3),
                        LocalTime.of(10, 0)));
    }

    @Test
    void shouldRejectMemberWithoutMemberProfile() {
        when(memberRepository.findByUser_Username("not-a-member"))
                .thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.reserveClassForUser("not-a-member", 101));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(sessionRepository, reservationRepository);
    }

    @Test
    void shouldRejectBookingWhenAccessValidationFails() {
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));
        when(memberRepository.findById(12)).thenReturn(Optional.of(member));
        doThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Access denied: Subscription payment is not paid"))
                .when(accessService)
                .validateAccessForBooking(
                        12,
                        ServiceType.CLASSES,
                        LocalDateTime.of(
                                LocalDate.of(2026, 12, 3),
                                LocalTime.of(10, 0)));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.reserveClass(12, 101));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verifyNoInteractions(reservationRepository);
    }

    @Test
    void shouldRejectDuplicateReservation() {
        ClassReservation existing = new ClassReservation();
        existing.setStatus(ReservationStatus.CONFIRMED);
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));
        when(memberRepository.findById(12)).thenReturn(Optional.of(member));
        when(reservationRepository.findByMember_IdAndClassSession_Id(12, 101))
                .thenReturn(Optional.of(existing));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.reserveClass(12, 101));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(reservationRepository, never()).save(any(ClassReservation.class));
    }
}
