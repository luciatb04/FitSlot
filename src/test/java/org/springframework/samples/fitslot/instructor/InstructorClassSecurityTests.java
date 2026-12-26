package org.springframework.samples.fitslot.instructor;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class InstructorClassSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(authorities = "MEMBER")
    void shouldDenyMembersAccessToInstructorParticipants() throws Exception {
        mockMvc.perform(
                get("/api/v1/instructors/me/classes/110/participants"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "MEMBER")
    void shouldDenyMembersAccessToClassCancellation() throws Exception {
        mockMvc.perform(
                post("/api/v1/instructors/me/classes/9010/cancel"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = "INSTRUCTOR")
    void shouldReturnSeededConfirmedAndWaitingListMembers() throws Exception {
        mockMvc.perform(
                get("/api/v1/instructors/me/classes/9010/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].firstName").value("James"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$[1].firstName").value("Emily"))
                .andExpect(jsonPath("$[1].status").value("WAITING_LIST"))
                .andExpect(jsonPath("$[1].waitingListPosition").value(1))
                .andExpect(jsonPath("$[2].firstName").value("Olivia"))
                .andExpect(jsonPath("$[2].status").value("WAITING_LIST"))
                .andExpect(jsonPath("$[2].waitingListPosition").value(2));
    }
}
