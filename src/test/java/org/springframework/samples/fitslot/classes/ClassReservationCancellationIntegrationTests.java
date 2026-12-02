package org.springframework.samples.fitslot.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassReservationCancellationIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClassSessionRepository sessionRepository;

    @Autowired
    private ClassReservationRepository reservationRepository;

    @Autowired
    private MemberRepository memberRepository;

    private ClassReservation reservation;

    @BeforeEach
    void createReservationForSeededMember() {
        Member member = memberRepository.findByUser_Username("member1")
                .orElseThrow();
        ClassSession session = sessionRepository.findById(110)
                .orElseThrow();
        session.setDate(LocalDate.now().plusDays(1));
        sessionRepository.save(session);

        reservation = new ClassReservation();
        reservation.setMember(member);
        reservation.setClassSession(session);
        reservation.setReservationTime(LocalDateTime.now().minusHours(1));
        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation = reservationRepository.save(reservation);
    }

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void memberCanCancelTheirOwnReservation() throws Exception {
        mockMvc.perform(delete("/api/v1/class-sessions/110/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.classSessionId").value(110))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.lateCancellation").value(false))
                .andExpect(jsonPath("$.penaltyApplied").value(false));

        ClassReservation cancelled = reservationRepository
                .findById(reservation.getId())
                .orElseThrow();
        assertEquals(ReservationStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    @WithMockUser(username = "member2", authorities = "MEMBER")
    void memberCannotCancelAnotherMembersReservation() throws Exception {
        mockMvc.perform(delete("/api/v1/class-sessions/110/reservations"))
                .andExpect(status().isNotFound());

        ClassReservation unchanged = reservationRepository
                .findById(reservation.getId())
                .orElseThrow();
        assertEquals(ReservationStatus.CONFIRMED, unchanged.getStatus());
    }
}
