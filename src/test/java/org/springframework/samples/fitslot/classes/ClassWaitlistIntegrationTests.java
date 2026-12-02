package org.springframework.samples.fitslot.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassWaitlistIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClassReservationRepository reservationRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    @WithMockUser(username = "member2", authorities = "MEMBER")
    void memberCanJoinTheWaitlistAndReceivesTheirPosition() throws Exception {
        mockMvc.perform(post("/api/v1/class-sessions/9002/reservations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.classSessionId").value(9002))
                .andExpect(jsonPath("$.status").value("WAITING_LIST"))
                .andExpect(jsonPath("$.waitingListPosition").value(1));
    }

    @Test
    @WithMockUser(username = "member4", authorities = "MEMBER")
    void memberCanRetrieveTheirPositionInTheWaitlist() throws Exception {
        mockMvc.perform(get("/api/v1/class-sessions/reservations/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].classSessionId").value(9003))
                .andExpect(jsonPath("$[0].status").value("WAITING_LIST"))
                .andExpect(jsonPath("$[0].waitingListPosition").value(2));
    }

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void cancellingAConfirmedSpotPromotesTheFirstEligibleMember() throws Exception {
        mockMvc.perform(delete("/api/v1/class-sessions/9003/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        Integer firstMemberId = memberRepository
                .findByUser_Username("member2")
                .orElseThrow()
                .getId();
        Integer secondMemberId = memberRepository
                .findByUser_Username("member4")
                .orElseThrow()
                .getId();

        assertEquals(
                ReservationStatus.CONFIRMED,
                reservationRepository
                        .findByMember_IdAndClassSession_Id(firstMemberId, 9003)
                        .orElseThrow()
                        .getStatus());
        assertEquals(
                ReservationStatus.WAITING_LIST,
                reservationRepository
                        .findByMember_IdAndClassSession_Id(secondMemberId, 9003)
                        .orElseThrow()
                        .getStatus());
    }
}
