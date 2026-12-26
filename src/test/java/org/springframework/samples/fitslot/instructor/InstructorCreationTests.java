package org.springframework.samples.fitslot.instructor;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InstructorCreationTests {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions create(String username, String password, int gymId) throws Exception {
        return mockMvc.perform(post("/api/v1/instructors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"firstName":"Ana","lastName":"Ruiz","city":"Sevilla","email":"ana@example.com",
                     "username":"%s","password":"%s","gymId":%d}
                    """.formatted(username, password, gymId)));
    }

    @Test
    @WithMockUser(username = "gym_owner1", authorities = "GYM_OWNER")
    void createsAnInstructorWhoIsListedAndCanSignIn() throws Exception {
        create("ana", "Password123!", 1)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value("ana"))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        mockMvc.perform(get("/api/v1/gyms/instructors").param("userId", "2"))
                .andExpect(jsonPath("$[*].user.username", hasItem("ana")));

        mockMvc.perform(post("/api/v1/auth/signin")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"username":"ana","password":"Password123!"}
                    """))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "gym_owner1", authorities = "GYM_OWNER")
    void rejectsTakenUsernamesShortPasswordsAndOtherGyms() throws Exception {
        create("instructor1", "Password123!", 1)
                .andExpect(status().isConflict());
        create("ana", "short", 1).andExpect(status().isBadRequest());
        create("ana", "Password123!", 999).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "instructor1", authorities = "INSTRUCTOR")
    void onlyGymOwnersCanCreateInstructors() throws Exception {
        create("ana", "Password123!", 1).andExpect(status().isForbidden());
    }
}
