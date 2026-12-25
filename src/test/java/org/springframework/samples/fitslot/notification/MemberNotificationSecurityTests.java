package org.springframework.samples.fitslot.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MemberNotificationSecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void shouldAllowMembersToReadTheirNotifications() throws Exception {
        mockMvc.perform(get("/api/v1/members/me/notifications"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "member1", authorities = "MEMBER")
    void shouldRestrictReadUpdatesToTheAuthenticatedMember()
            throws Exception {
        mockMvc.perform(
                patch("/api/v1/members/me/notifications/999/read"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "GYM_OWNER")
    void shouldDenyOtherRolesAccessToMemberNotifications()
            throws Exception {
        mockMvc.perform(get("/api/v1/members/me/notifications"))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                patch("/api/v1/members/me/notifications/999/read"))
                .andExpect(status().isForbidden());
    }
}
