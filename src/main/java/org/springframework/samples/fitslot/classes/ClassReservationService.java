
package org.springframework.samples.fitslot.classes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.access.AccessService;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.membership.MemberSubscription;
import org.springframework.samples.fitslot.membership.MemberSubscriptionRepository;
import org.springframework.samples.fitslot.membership.ServiceType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ClassReservationService {

        private final ClassReservationRepository reservationRepository;
        private final ClassSessionRepository sessionRepository;
        private final MemberRepository memberRepository;
        private final AccessService accessService;
        private final MemberSubscriptionRepository subscriptionRepository;
        private final Clock clock;

        public ClassReservationService(
                        ClassReservationRepository reservationRepository,
                        ClassSessionRepository sessionRepository,
                        MemberRepository memberRepository,
                        AccessService accessService,
                        MemberSubscriptionRepository subscriptionRepository,
                        Clock clock) {

                this.reservationRepository = reservationRepository;
                this.sessionRepository = sessionRepository;
                this.memberRepository = memberRepository;
                this.accessService = accessService;
                this.subscriptionRepository = subscriptionRepository;
                this.clock = clock;
        }

        // Find the member associated with the authenticated user
        private Member findAuthenticatedMember(String username) {

                return memberRepository.findByUser_Username(username)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.FORBIDDEN,
                                                "Authenticated user is not a member"));
        }

        // Book a class for the authenticated member
        @Transactional
        public ClassReservation reserveClassForUser(
                        String username,
                        Integer sessionId) {

                Member member = findAuthenticatedMember(username);

                return reserveClass(member.getId(), sessionId);
        }

        // Book a class or join the waiting list
        @Transactional
        public ClassReservation reserveClass(
                        Integer memberId,
                        Integer sessionId) {

                // Lock the session to prevent overbooking
                ClassSession session = sessionRepository
                                .findByIdForUpdate(sessionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Class session not found"));

                if (session.isCancelled()) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Class session has been cancelled");
                }

                Member member = memberRepository
                                .findById(memberId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Member not found"));

                LocalDateTime sessionStart = LocalDateTime.of(
                                session.getDate(),
                                session.getStartTime());

                // Validate membership, certificate and access permissions
                MemberSubscription subscription = accessService.validateAccessForBooking(
                                memberId,
                                ServiceType.CLASSES,
                                sessionStart);

                // Prevent duplicate reservations
                ClassReservation reservation = reservationRepository
                                .findByMember_IdAndClassSession_Id(
                                                memberId,
                                                sessionId)
                                .orElse(null);

                if (reservation != null &&
                                reservation.getStatus() != ReservationStatus.CANCELLED) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Member already has a reservation");
                }

                // Give priority to members on the waiting list
                promoteWaitingMembers(session);

                long confirmed = reservationRepository
                                .countByClassSession_IdAndStatus(
                                                sessionId,
                                                ReservationStatus.CONFIRMED);

                // Create a new reservation or reactivate a cancelled one
                if (reservation == null) {
                        reservation = new ClassReservation();
                        reservation.setMember(member);
                        reservation.setClassSession(session);
                }

                reservation.setSubscription(subscription);
                reservation.setReservationTime(LocalDateTime.now(clock));

                // Confirm the reservation if a spot is available
                if (confirmed < session.getMaxCapacity()) {
                        reservation.setStatus(ReservationStatus.CONFIRMED);
                } else {
                        reservation.setStatus(ReservationStatus.WAITING_LIST);
                }

                return reservationRepository.save(reservation);
        }

        // Cancel a reservation for the authenticated member
        @Transactional
        public ClassCancellationResponse cancelReservationForUser(
                        String username,
                        Integer sessionId) {

                Member member = findAuthenticatedMember(username);

                return cancelReservation(
                                member.getId(),
                                sessionId);
        }

        // Cancel a reservation and apply a late cancellation penalty
        @Transactional
        public ClassCancellationResponse cancelReservation(
                        Integer memberId,
                        Integer sessionId) {

                // Lock the session during cancellation
                ClassSession session = sessionRepository
                                .findByIdForUpdate(sessionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Class session not found"));

                // Find the reservation belonging to this member
                ClassReservation reservation = reservationRepository
                                .findByMember_IdAndClassSession_Id(
                                                memberId,
                                                sessionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Reservation not found"));

                // Prevent duplicate cancellations
                if (reservation.getStatus() == ReservationStatus.CANCELLED) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Reservation is already cancelled");
                }

                LocalDateTime now = LocalDateTime.now(clock);

                LocalDateTime sessionStart = LocalDateTime.of(
                                session.getDate(),
                                session.getStartTime());

                // Prevent cancellation after the class has started
                if (!now.isBefore(sessionStart)) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Cannot cancel a class that has already started");
                }

                boolean wasConfirmed = reservation.getStatus() == ReservationStatus.CONFIRMED;

                // A cancellation is late if it occurs less than two hours
                // before the class and the reservation was confirmed
                boolean lateCancellation = wasConfirmed
                                && now.isAfter(sessionStart.minusHours(2));

                boolean penaltyApplied = false;

                String message = "Reservation cancelled successfully";

                // Apply the late cancellation penalty
                if (lateCancellation) {

                        MemberSubscription bookedSubscription = reservation.getSubscription();

                        if (bookedSubscription != null) {

                                MemberSubscription subscription = subscriptionRepository
                                                .findByIdForCancellation(
                                                                bookedSubscription.getId())
                                                .orElseThrow(() -> new ResponseStatusException(
                                                                HttpStatus.CONFLICT,
                                                                "Booking subscription not found"));

                                // Only entry-based memberships have entries to deduct
                                if (subscription.getTier().getEntryQuota() != null) {

                                        Integer remaining = subscription.getRemainingEntries();

                                        if (remaining != null && remaining > 0) {

                                                subscription.setRemainingEntries(
                                                                remaining - 1);

                                                subscriptionRepository.save(subscription);

                                                penaltyApplied = true;

                                                message = "Reservation cancelled. "
                                                                + "One entry has been deducted.";

                                        } else {

                                                message = "Reservation cancelled late. "
                                                                + "No remaining entries to deduct.";
                                        }

                                } else {

                                        message = "Reservation cancelled late. "
                                                        + "No entry-based penalty applies.";
                                }

                        } else {

                                message = "Reservation cancelled late. "
                                                + "The original subscription could not "
                                                + "be identified for the penalty.";
                        }
                }

                // Cancel the reservation
                reservation.setStatus(ReservationStatus.CANCELLED);

                reservationRepository.save(reservation);

                // Release the spot and promote eligible waiting members
                promoteWaitingMembers(session);

                return new ClassCancellationResponse(
                                sessionId,
                                ReservationStatus.CANCELLED,
                                lateCancellation,
                                penaltyApplied,
                                message);
        }

        private void promoteWaitingMembers(ClassSession session) {

                long confirmed = reservationRepository
                                .countByClassSession_IdAndStatus(
                                                session.getId(),
                                                ReservationStatus.CONFIRMED);

                var waitingList = reservationRepository
                                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                                session.getId(),
                                                ReservationStatus.WAITING_LIST);

                LocalDateTime sessionStart = LocalDateTime.of(
                                session.getDate(),
                                session.getStartTime());

                for (ClassReservation waiting : waitingList) {

                        if (confirmed >= session.getMaxCapacity()) {
                                break;
                        }

                        var subscription = accessService.findBookingSubscription(
                                        waiting.getMember().getId(),
                                        sessionStart);

                        if (subscription.isEmpty()) {
                                continue;
                        }

                        waiting.setSubscription(subscription.get());
                        waiting.setStatus(ReservationStatus.CONFIRMED);

                        reservationRepository.save(waiting);

                        confirmed++;
                }
        }

        @Transactional(readOnly = true)
        public List<ClassReservationResponse> getMyReservations(
                        String username) {

                Member member = findAuthenticatedMember(username);

                return reservationRepository
                                .findByMember_Id(member.getId())
                                .stream()
                                .filter(reservation -> reservation.getStatus() != ReservationStatus.CANCELLED)
                                .map(this::toResponse)
                                .toList();
        }

        private Integer calculateWaitingListPosition(
                        ClassReservation reservation) {

                if (reservation.getStatus() != ReservationStatus.WAITING_LIST) {
                        return null;
                }

                List<ClassReservation> waitingList = reservationRepository
                                .findByClassSession_IdAndStatusOrderByReservationTimeAscIdAsc(
                                                reservation.getClassSession().getId(),
                                                ReservationStatus.WAITING_LIST);

                for (int i = 0; i < waitingList.size(); i++) {

                        if (reservation.getId().equals(
                                        waitingList.get(i).getId())) {

                                return i + 1;
                        }
                }

                return null;
        }

        private ClassReservationResponse toResponse(
                        ClassReservation reservation) {

                return ClassReservationResponse.fromEntity(
                                reservation,
                                reservation.getClassSession().getId(),
                                calculateWaitingListPosition(reservation));
        }

        @Transactional
        public ClassReservationResponse reserveClassResponseForUser(
                        String username,
                        Integer sessionId) {

                ClassReservation reservation = reserveClassForUser(username, sessionId);

                return toResponse(reservation);
        }
}
