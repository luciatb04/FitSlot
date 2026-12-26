package org.springframework.samples.fitslot.profile;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @CsvSource({
            "admin1, ADMIN, Laura Bennett, admin1@fitslot.example.com, false, false, false",
            "gym_owner1, GYM_OWNER, John Doe, gym_owner1@fitslot.example.com, false, false, true",
            "receptionist1, RECEPTIONIST, Sarah Mitchell, receptionist1@fitslot.example.com, false, false, false",
            "instructor1, INSTRUCTOR, James Carter, instructor1@fitslot.example.com, false, true, true",
            "member1, MEMBER, James Smith, james.smith@example.com, true, false, false"
    })
    void returnsTheInformationOfEachRole(String username, String role, String name, String email,
            boolean hasTelephone, boolean hasCity, boolean hasGyms) throws Exception {
        mockMvc.perform(get("/api/v1/profile/me")
                .with(user(username).authorities(new SimpleGrantedAuthority(role))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value(role))
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(hasTelephone ? jsonPath("$.telephone").exists() : jsonPath("$.telephone").doesNotExist())
                .andExpect(hasCity ? jsonPath("$.city").exists() : jsonPath("$.city").doesNotExist())
                .andExpect(hasGyms ? jsonPath("$.gyms[0]").value("FitSlot") : jsonPath("$.gyms").doesNotExist());
    }

    @Test
    void neverExposesInstructorPasswords() throws Exception {
        mockMvc.perform(get("/api/v1/instructors")
                .with(user("member1").authorities(new SimpleGrantedAuthority("MEMBER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].user.username").exists())
                .andExpect(jsonPath("$..password").isEmpty());
    }

    @Test
    void deniesAnonymousUsers() throws Exception {
        mockMvc.perform(get("/api/v1/profile/me")).andExpect(status().isUnauthorized());
    }
}
