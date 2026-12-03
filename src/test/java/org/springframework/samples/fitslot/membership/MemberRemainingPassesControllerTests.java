package org.springframework.samples.fitslot.membership;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.samples.fitslot.auth.AuthService;
import org.springframework.samples.fitslot.auth.payload.request.SignupRequest;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MemberRemainingPassesControllerTests {

    private static final String ENDPOINT = "/api/v1/members/{memberId}/remaining-passes";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AuthService authService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MemberSubscriptionRepository subscriptionRepository;

    @Autowired
    private MembershipTierRepository tierRepository;

    @Test
    void gymOwnerCanReadCurrentPayPerVisitPasses() throws Exception {
        MemberSubscription subscription = createSubscription(3, 7);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(subscription.getMember().getId()))
            .andExpect(jsonPath("$.subscriptionId").value(subscription.getId()))
            .andExpect(jsonPath("$.tierName").value("10 Entries"))
            .andExpect(jsonPath("$.totalPasses").value(10))
            .andExpect(jsonPath("$.remainingPasses").value(7));
    }

    @Test
    void returnsZeroWhenThePayPerVisitSubscriptionHasNoPassesLeft() throws Exception {
        MemberSubscription subscription = createSubscription(3, 0);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("RECEPTIONIST")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.remainingPasses").value(0));
    }

    @Test
    void reportsTheLatestSubscriptionValue() throws Exception {
        MemberSubscription subscription = createSubscription(3, 7);
        subscription.setRemainingEntries(4);
        subscriptionRepository.save(subscription);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.remainingPasses").value(4));
    }

    @Test
    void rejectsMembersWithoutAnActivePayPerVisitSubscription() throws Exception {
        MemberSubscription subscription = createSubscription(1, null);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message")
                .value("Member does not have an active pay-per-visit subscription"));
    }

    @Test
    void rejectsMembersWithNoConfiguredRemainingPassCount() throws Exception {
        MemberSubscription subscription = createSubscription(3, null);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message")
                .value("Remaining passes are not configured correctly for this subscription"));
    }

    @Test
    void deniesMembersAndUnauthenticatedUsers() throws Exception {
        MemberSubscription subscription = createSubscription(3, 7);

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId())
                .with(staffUser("MEMBER")))
            .andExpect(status().isForbidden());

        mockMvc.perform(get(ENDPOINT, subscription.getMember().getId()))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void gymOwnerCanOpenTheMemberDirectoryAndProfileForReadOnlyViewing() throws Exception {
        Member member = createMemberAccount().member();

        mockMvc.perform(get("/api/v1/members").with(staffUser("GYM_OWNER")))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/members/{memberId}", member.getId())
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(member.getId()));
    }

    @Test
    void gymOwnerCannotUpdateMemberContactDetails() throws Exception {
        Member member = createMemberAccount().member();

        mockMvc.perform(put("/api/v1/members/{memberId}", member.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "firstName": "Ada",
                      "lastName": "Lovelace",
                      "email": "ada@example.com",
                      "telephone": "123456789"
                    }
                    """)
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isForbidden());
    }

    @Test
    void returnsNotFoundForAnUnknownMember() throws Exception {
        mockMvc.perform(get(ENDPOINT, Integer.MAX_VALUE)
                .with(staffUser("GYM_OWNER")))
            .andExpect(status().isNotFound());
    }

    private MemberSubscription createSubscription(Integer tierId, Integer remainingEntries) {
        Member member = createMemberAccount().member();
        MembershipTier tier = tierRepository.findById(tierId).orElseThrow();
        LocalDate today = LocalDate.now();

        MemberSubscription subscription = new MemberSubscription();
        subscription.setMember(member);
        subscription.setTier(tier);
        subscription.setStartDate(today.minusDays(5));
        subscription.setEndDate(today.plusDays(5));
        subscription.setStatus(SubscriptionStatus.ACTIVE);
        subscription.setRemainingEntries(remainingEntries);
        subscription.setFrozenDaysUsed(0);
        return subscriptionRepository.save(subscription);
    }

    private MemberAccount createMemberAccount() {
        String username = "remaining-passes-" + UUID.randomUUID();
        SignupRequest request = new SignupRequest();
        request.setUsername(username);
        request.setPassword("test-password");
        request.setAuthority("member");
        request.setFirstName("Ada");
        request.setLastName("Lovelace");
        request.setEmail(username + "@example.com");
        authService.createUser(request);
        Member member = memberRepository.findByUser_Username(username).orElseThrow();
        return new MemberAccount(member, username);
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor staffUser(String authority) {
        return user("test-staff").authorities(new SimpleGrantedAuthority(authority));
    }

    private record MemberAccount(Member member, String username) {
    }
}
