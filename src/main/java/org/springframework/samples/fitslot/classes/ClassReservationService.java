
package org.springframework.samples.fitslot.classes;

import java.time.LocalDateTime;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.access.AccessService;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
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

    public ClassReservationService(
            ClassReservationRepository reservationRepository,
            ClassSessionRepository sessionRepository,
            MemberRepository memberRepository,
            AccessService accessService) {

        this.reservationRepository = reservationRepository;
        this.sessionRepository = sessionRepository;
        this.memberRepository = memberRepository;
        this.accessService = accessService;
    }


    @Transactional
    public ClassReservation reserveClassForUser(
            String username,
            Integer sessionId) {

        Member member = memberRepository
                .findByUser_Username(username)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Authenticated user is not a member"));

        return reserveClass(member.getId(), sessionId);
    }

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

        Member member = memberRepository
                .findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Member not found"));

        // Validate membership, certificate and access permissions
        LocalDateTime sessionStart = LocalDateTime.of(
                session.getDate(),
                session.getStartTime());

        accessService.validateAccessForBooking(
                memberId,
                ServiceType.CLASSES,
                sessionStart);

        // Prevent duplicate reservations
        ClassReservation reservation = reservationRepository
                .findByMember_IdAndClassSession_Id(
                        memberId, sessionId)
                .orElse(null);

        if (reservation != null &&
                reservation.getStatus() != ReservationStatus.CANCELLED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Member already has a reservation");
        }

        // Give priority to members on the waiting list
        promoteWaitingMembers(session);

        // Count confirmed reservations
        long confirmed = reservationRepository
                .countByClassSession_IdAndStatus(
                        sessionId,
                        ReservationStatus.CONFIRMED);

        // Create or reactivate the reservation
        if (reservation == null) {
            reservation = new ClassReservation();
            reservation.setMember(member);
            reservation.setClassSession(session);
        }

        reservation.setReservationTime(LocalDateTime.now());

        // Confirm the reservation or join the waiting list
        if (confirmed < session.getMaxCapacity()) {
            reservation.setStatus(ReservationStatus.CONFIRMED);
        } else {
            reservation.setStatus(ReservationStatus.WAITING_LIST);
        }

        return reservationRepository.save(reservation);
    }

    @Transactional
    public void cancelReservation(
            Integer memberId,
            Integer sessionId) {

        ClassSession session = sessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Class session not found"));

        ClassReservation reservation = reservationRepository
                .findByMember_IdAndClassSession_Id(
                        memberId, sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reservation not found"));

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Reservation is already cancelled");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservationRepository.save(reservation);

        promoteWaitingMembers(session);
    }

    private void promoteWaitingMembers(ClassSession session) {

        long confirmed = reservationRepository
                .countByClassSession_IdAndStatus(
                        session.getId(),
                        ReservationStatus.CONFIRMED);

        var waitingList = reservationRepository
                .findByClassSession_IdAndStatusOrderByReservationTimeAsc(
                        session.getId(),
                        ReservationStatus.WAITING_LIST);

        LocalDateTime sessionStart = LocalDateTime.of(
                session.getDate(),
                session.getStartTime());

        for (ClassReservation waiting : waitingList) {

            if (confirmed >= session.getMaxCapacity()) {
                break;
            }

            // Revalidate access before confirming a waiting member
            if (!accessService.canBookClass(
                    waiting.getMember().getId(),
                    sessionStart)) {
                continue;
            }

            waiting.setStatus(ReservationStatus.CONFIRMED);
            reservationRepository.save(waiting);

            confirmed++;
        }
    }
}
