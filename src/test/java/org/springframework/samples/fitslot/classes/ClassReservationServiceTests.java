package org.springframework.samples.fitslot.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.access.AccessService;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.membership.MemberSubscription;
import org.springframework.samples.fitslot.membership.MemberSubscriptionRepository;
import org.springframework.samples.fitslot.membership.ServiceType;
import org.springframework.samples.fitslot.membership.MembershipTier;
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

    @Mock
    private MemberSubscriptionRepository subscriptionRepository;

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-02T13:00:00Z"),
            ZoneId.of("Europe/Madrid"));

    private ClassReservationService service;
    private ClassSession session;
    private Member member;

    @BeforeEach
    void setUp() {
        service = new ClassReservationService(
                reservationRepository,
                sessionRepository,
                memberRepository,
                accessService,
                subscriptionRepository,
                clock);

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
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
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
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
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

    @Test
    void shouldRejectBookingForCancelledClass() {
        session.setCancelled(true);
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.reserveClass(12, 101));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verifyNoInteractions(memberRepository, accessService, reservationRepository);
    }

    @Test
    void shouldCancelConfirmedReservationBeforeClassWithoutPenalty() {
        ClassReservation reservation = reservation(ReservationStatus.CONFIRMED);
        prepareCancellation(reservation);
        stubNoConfirmedReservations();
        when(memberRepository.findByUser_Username("member12"))
                .thenReturn(Optional.of(member));

        ClassCancellationResponse response =
                service.cancelReservationForUser("member12", 101);

        assertEquals(ReservationStatus.CANCELLED, response.status());
        assertFalse(response.lateCancellation());
        assertFalse(response.penaltyApplied());
        assertEquals("Reservation cancelled successfully", response.message());
        assertEquals(ReservationStatus.CANCELLED, reservation.getStatus());
        verify(memberRepository).findByUser_Username("member12");
        verify(subscriptionRepository, never()).findByIdForCancellation(any());
    }

    @Test
    void shouldDeductAnEntryForLateCancellationWithEntryBasedSubscription() {
        session.setDate(LocalDate.of(2026, 12, 2));
        session.setStartTime(LocalTime.of(15, 0));
        ClassReservation reservation = reservation(ReservationStatus.CONFIRMED);
        MemberSubscription subscription = new MemberSubscription();
        subscription.setId(77);
        subscription.setRemainingEntries(3);
        MembershipTier tier = new MembershipTier();
        tier.setEntryQuota(10);
        subscription.setTier(tier);
        reservation.setSubscription(subscription);
        prepareCancellation(reservation);
        stubNoConfirmedReservations();
        when(subscriptionRepository.findByIdForCancellation(77))
                .thenReturn(Optional.of(subscription));

        ClassCancellationResponse response =
                service.cancelReservation(12, 101);

        assertTrue(response.lateCancellation());
        assertTrue(response.penaltyApplied());
        assertEquals(2, subscription.getRemainingEntries());
        assertEquals(
                "Reservation cancelled. One entry has been deducted.",
                response.message());
        verify(subscriptionRepository).save(subscription);
    }

    @Test
    void shouldRemoveWaitingListReservationWithoutPenalty() {
        ClassReservation reservation = reservation(ReservationStatus.WAITING_LIST);
        prepareCancellation(reservation);
        stubNoConfirmedReservations();

        ClassCancellationResponse response =
                service.cancelReservation(12, 101);

        assertEquals(ReservationStatus.CANCELLED, response.status());
        assertFalse(response.lateCancellation());
        assertFalse(response.penaltyApplied());
        verify(subscriptionRepository, never()).findByIdForCancellation(any());
    }

    @Test
    void shouldRejectCancellationAfterClassHasStarted() {
        session.setDate(LocalDate.of(2026, 12, 2));
        session.setStartTime(LocalTime.of(13, 59));
        ClassReservation reservation = reservation(ReservationStatus.CONFIRMED);
        prepareCancellation(reservation);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.cancelReservation(12, 101));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        verify(reservationRepository, never()).save(any(ClassReservation.class));
    }

    @Test
    void shouldRejectAlreadyCancelledReservation() {
        ClassReservation reservation = reservation(ReservationStatus.CANCELLED);
        prepareCancellation(reservation);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> service.cancelReservation(12, 101));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(reservationRepository, never()).save(any(ClassReservation.class));
    }

    @Test
    void shouldPromoteEligibleWaitingMemberAfterCancellation() {
        ClassReservation reservation = reservation(ReservationStatus.CONFIRMED);
        ClassReservation waitingReservation =
                new ClassReservation();
        Member waitingMember = new Member();
        waitingMember.setId(13);
        waitingReservation.setMember(waitingMember);
        waitingReservation.setClassSession(session);
        waitingReservation.setStatus(ReservationStatus.WAITING_LIST);
        prepareCancellation(reservation);
        stubNoConfirmedReservations();
        when(reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                        101,
                        ReservationStatus.WAITING_LIST))
                .thenReturn(List.of(waitingReservation));
        MemberSubscription eligibleSubscription = new MemberSubscription();
        eligibleSubscription.setId(88);
        when(accessService.findBookingSubscription(
                13,
                LocalDateTime.of(
                        LocalDate.of(2026, 12, 3),
                        LocalTime.of(10, 0))))
                .thenReturn(Optional.of(eligibleSubscription));

        service.cancelReservation(12, 101);

        assertEquals(ReservationStatus.CONFIRMED, waitingReservation.getStatus());
        assertEquals(eligibleSubscription, waitingReservation.getSubscription());
        verify(reservationRepository).save(argThat(saved ->
                saved.getStatus() == ReservationStatus.CONFIRMED
                        && saved.getSubscription() == eligibleSubscription));
    }

    private ClassReservation reservation(ReservationStatus status) {
        ClassReservation reservation = new ClassReservation();
        reservation.setMember(member);
        reservation.setClassSession(session);
        reservation.setStatus(status);
        reservation.setReservationTime(LocalDateTime.now(clock).minusDays(1));
        return reservation;
    }

    private void prepareCancellation(ClassReservation reservation) {
        when(sessionRepository.findByIdForUpdate(101))
                .thenReturn(Optional.of(session));
        when(reservationRepository.findByMember_IdAndClassSession_Id(12, 101))
                .thenReturn(Optional.of(reservation));
    }

    private void stubNoConfirmedReservations() {
        when(reservationRepository.countByClassSession_IdAndStatus(
                101,
                ReservationStatus.CONFIRMED))
                .thenReturn(0L);
    }
}
