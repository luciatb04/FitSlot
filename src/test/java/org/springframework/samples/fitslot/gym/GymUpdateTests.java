package org.springframework.samples.fitslot.gym;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class GymUpdateTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "gym_owner1", authorities = "GYM_OWNER")
    void updatesContactDetailsButNotThePlanOrOwner() throws Exception {
        mockMvc.perform(put("/api/v1/gyms/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"New name","address":"New street, 1","telephone":"955000000",
                     "email":"new@fitslot.example.com","plan":"BASIC"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New name"))
                .andExpect(jsonPath("$.email").value("new@fitslot.example.com"))
                .andExpect(jsonPath("$.plan").value("PLATINUM"))
                .andExpect(jsonPath("$.gymOwner.id").value(1));
    }
}
