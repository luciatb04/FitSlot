package org.springframework.samples.fitslot.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.classes.ClassSession;
import org.springframework.samples.fitslot.classes.ClassSessionRepository;
import org.springframework.samples.fitslot.classes.InstructorSubstitution.InstructorSubstitutionService;
import org.springframework.samples.fitslot.instructor.Instructor;
import org.springframework.samples.fitslot.instructor.InstructorAvailability;
import org.springframework.samples.fitslot.instructor.InstructorAvailabilityRepository;
import org.springframework.samples.fitslot.instructor.InstructorRepository;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class InstructorChangeNotificationIntegrationTests {

    @Autowired
    private InstructorSubstitutionService substitutionService;

    @Autowired
    private ClassSessionRepository classSessionRepository;

    @Autowired
    private InstructorRepository instructorRepository;

    @Autowired
    private InstructorAvailabilityRepository availabilityRepository;

    @Autowired
    private MemberNotificationRepository notificationRepository;

    @Test
    @WithMockUser(username = "gym_owner1", authorities = "GYM_OWNER")
    void instructorChangeNotifiesConfirmedAndWaitingMembers() {
        ClassSession session = classSessionRepository.findById(9010)
                .orElseThrow();
        Instructor substitute = instructorRepository.findById(2)
                .orElseThrow();
        InstructorAvailability availability = new InstructorAvailability();
        availability.setInstructor(substitute);
        availability.setDate(session.getDate());
        availability.setStartTime(LocalTime.of(9, 0));
        availability.setEndTime(LocalTime.of(12, 0));
        availabilityRepository.save(availability);

        substitutionService.substituteInstructor(session.getId(), substitute.getId());

        List<MemberNotification> jamesNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(1);
        List<MemberNotification> emilyNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(2);
        List<MemberNotification> oliviaNotifications =
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(4);

        assertEquals(1, jamesNotifications.size());
        assertEquals(1, emilyNotifications.size());
        assertEquals(1, oliviaNotifications.size());
        assertEquals(
                "The instructor for Yoga - Roster Demo has changed from James Carter to Helen Leary.",
                jamesNotifications.get(0).getMessage());
        assertEquals(9010, jamesNotifications.get(0).getClassSession().getId());
        assertEquals(9010, emilyNotifications.get(0).getClassSession().getId());
        assertEquals(9010, oliviaNotifications.get(0).getClassSession().getId());
        assertFalse(jamesNotifications.get(0).isRead());
        assertEquals(
                0,
                notificationRepository
                        .findByMember_IdOrderByCreatedAtDescIdDesc(3)
                        .size());
    }
}
