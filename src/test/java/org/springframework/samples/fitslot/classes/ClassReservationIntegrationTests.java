package org.springframework.samples.fitslot.classes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.medicalcertificate.MedicalCertificate;
import org.springframework.samples.fitslot.medicalcertificate.MedicalCertificateRepository;
import org.springframework.samples.fitslot.membership.MemberSubscription;
import org.springframework.samples.fitslot.membership.MemberSubscriptionRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassReservationIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClassSessionRepository sessionRepository;

    @Autowired
    private MedicalCertificateRepository certificateRepository;

    @Autowired
    private MemberSubscriptionRepository subscriptionRepository;

    @BeforeEach
    void makeSeededMemberEligibleForUpcomingClass() {
        LocalDate today = LocalDate.now();

        ClassSession session = sessionRepository.findById(110).orElseThrow();
        session.setDate(today.plusDays(1));
        sessionRepository.save(session);

        MedicalCertificate certificate = certificateRepository.findById(1).orElseThrow();
        certificate.setIssueDate(today.minusDays(1));
        certificate.setExpiryDate(today.plusDays(30));
        certificateRepository.save(certificate);

        MemberSubscription subscription = subscriptionRepository.findById(1).orElseThrow();
        subscription.setStartDate(today.minusDays(1));
        subscription.setEndDate(today.plusDays(30));
        subscriptionRepository.save(subscription);
    }

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void memberCanReserveAnEligibleUpcomingClass() throws Exception {
        mockMvc.perform(post("/api/v1/class-sessions/110/reservations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classSessionId").value(110))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }
}
