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
class MemberQuestionSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void shouldAllowMembersToSubmitAndReadTheirQuestions() throws Exception {
        mockMvc.perform(post("/api/v1/members/me/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"question":"How can I use the sauna?"}
                        """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/members/me/questions"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "receptionist1", authorities = "RECEPTIONIST")
    void shouldNotAllowReceptionistsToUseMemberQuestionEndpointsYet()
            throws Exception {
        mockMvc.perform(get("/api/v1/members/me/questions"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/members/me/questions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"question":"How can I use the sauna?"}
                        """))
                .andExpect(status().isForbidden());
    }
}
