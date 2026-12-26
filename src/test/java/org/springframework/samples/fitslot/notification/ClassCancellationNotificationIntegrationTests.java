package org.springframework.samples.fitslot.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.classes.ClassReservationRepository;
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.ReservationStatus;
import org.springframework.samples.fitslot.instructor.InstructorClassService;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class ClassCancellationNotificationIntegrationTests {

    @Autowired
    private InstructorClassService instructorClassService;

    @Autowired
    private ClassSessionRepository classSessionRepository;

    @Autowired
    private ClassReservationRepository classReservationRepository;

    @Autowired
    private MemberNotificationRepository notificationRepository;

    @Test
    @WithMockUser(username = "instructor1", authorities = "INSTRUCTOR")
    void cancellationNotifiesOnlyBookedMembersAndPreservesClass() {
        instructorClassService.cancelClass(9010);

        var cancelledSession = classSessionRepository.findById(9010)
                .orElseThrow();
        assertTrue(cancelledSession.isCancelled());
        assertEquals(
                ReservationStatus.CANCELLED,
                classReservationRepository
                        .findByMember_IdAndClassSession_Id(1, 9010)
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                ReservationStatus.CANCELLED,
                classReservationRepository
                        .findByMember_IdAndClassSession_Id(2, 9010)
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                ReservationStatus.CANCELLED,
                classReservationRepository
                        .findByMember_IdAndClassSession_Id(4, 9010)
                        .orElseThrow()
                        .getStatus());

        List<MemberNotification> confirmedMemberNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(1);
        List<MemberNotification> waitingMemberNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(2);
        List<MemberNotification> secondWaitingMemberNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(4);

        assertEquals(1, confirmedMemberNotifications.size());
        assertEquals(1, waitingMemberNotifications.size());
        assertEquals(1, secondWaitingMemberNotifications.size());
        assertEquals(
                "The class Yoga - Roster Demo on "
                        + cancelledSession.getDate()
                        + " at 10:00 has been cancelled.",
                confirmedMemberNotifications.get(0).getMessage());
        assertNull(confirmedMemberNotifications.get(0)
                .getNewInstructorName());
        assertFalse(confirmedMemberNotifications.get(0).isRead());
        assertTrue(notificationRepository
                .findByMember_IdOrderByCreatedAtDescIdDesc(3)
                .isEmpty());
    }
}
