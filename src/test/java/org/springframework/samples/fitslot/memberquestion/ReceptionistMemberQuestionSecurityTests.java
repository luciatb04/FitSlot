package org.springframework.samples.fitslot.memberquestion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ReceptionistMemberQuestionSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "receptionist1", authorities = "RECEPTIONIST")
    void shouldAllowReceptionToViewTheQuestionQueue() throws Exception {
        mockMvc.perform(get("/api/v1/receptionist/member-questions"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "MEMBER")
    void shouldDenyMembersAccessToReceptionQuestionEndpoints()
            throws Exception {
        mockMvc.perform(get("/api/v1/receptionist/member-questions"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(
                        "/api/v1/receptionist/member-questions/900/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"answer":"The pool is on floor one."}
                        """))
                .andExpect(status().isForbidden());
    }
}
