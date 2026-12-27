package org.springframework.samples.fitslot.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.samples.fitslot.auth.AuthService;
import org.springframework.samples.fitslot.auth.payload.request.SignupRequest;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.membership.SubscriptionStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class MembershipFreezeControllerTests {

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

    @Autowired
    private MembershipFreezeRepository freezeRepository;

    @Autowired
    private MembershipFreezeService membershipFreezeService;

    @Test
    void memberCanFreezeCurrentMembershipWithValidInjuryCertificate() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptionId").value(subscription.getId()))
            .andExpect(jsonPath("$.tierName").value("Monthly"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.endDate").value(subscription.getEndDate().toString()))
            .andExpect(jsonPath("$.remainingFreezeDays").value(30));

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", today.toString())
                .param("endDate", today.plusDays(2).toString())
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptionId").value(subscription.getId()))
            .andExpect(jsonPath("$.status").value("FROZEN"))
            .andExpect(jsonPath("$.startDate").value(subscription.getStartDate().toString()))
            .andExpect(jsonPath("$.endDate").value(today.plusDays(23).toString()))
            .andExpect(jsonPath("$.frozenDaysUsed").value(3))
            .andExpect(jsonPath("$.remainingFreezeDays").value(27))
            .andExpect(jsonPath("$.freezePeriod.startDate").value(today.toString()))
            .andExpect(jsonPath("$.freezePeriod.endDate").value(today.plusDays(2).toString()));

        mockMvc.perform(get("/api/v1/access/members/{id}/check-in-info", account.member().getId())
                .with(user("receptionist1").authorities(new SimpleGrantedAuthority("RECEPTIONIST"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptions[0].status").value("FROZEN"))
            .andExpect(jsonPath("$.subscriptions[0].verificationStatus").value("FROZEN"));

        MembershipFreeze savedFreeze = freezeRepository
            .findFirstBySubscription_IdOrderByEndDateDesc(subscription.getId())
            .orElseThrow();
        assertThat(savedFreeze.getCertificateName()).isEqualTo("injury.pdf");
        assertThat(new String(savedFreeze.getCertificateContent()).startsWith("%PDF-")).isTrue();
    }

    @Test
    void completedFreezeRestoresMembershipStatus() {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);
        subscription.setStatus(SubscriptionStatus.FROZEN);
        subscriptionRepository.save(subscription);

        MembershipFreeze freeze = new MembershipFreeze();
        freeze.setSubscription(subscription);
        freeze.setStartDate(today.minusDays(2));
        freeze.setEndDate(today.minusDays(1));
        freeze.setCertificateName("injury.pdf");
        freeze.setCertificateContentType("application/pdf");
        freeze.setCertificateContent("%PDF-1.4 evidence".getBytes());
        freezeRepository.save(freeze);

        membershipFreezeService.synchronizeFreezeStatus(account.member().getId(), today);

        assertThat(subscriptionRepository.findById(subscription.getId()).orElseThrow().getStatus())
            .isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void preservesLegacyFrozenMembershipWithoutFreezeHistory() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);
        subscription.setStatus(SubscriptionStatus.FROZEN);
        subscriptionRepository.save(subscription);

        membershipFreezeService.synchronizeFreezeStatus(account.member().getId(), today);

        assertThat(subscriptionRepository.findById(subscription.getId()).orElseThrow().getStatus())
            .isEqualTo(SubscriptionStatus.FROZEN);
        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("FROZEN"));
    }

    @Test
    void returnsRemainingSessionsForPayPerVisitMembership() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createSubscription(
            account.member(),
            today.minusDays(5),
            today.plusDays(5),
            3,
            SubscriptionStatus.ACTIVE,
            4
        );

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tierName").value("10 Entries"))
            .andExpect(jsonPath("$.entryQuota").value(10))
            .andExpect(jsonPath("$.remainingEntries").value(4))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void preservesZeroRemainingSessionsForPayPerVisitMembership() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        createSubscription(
            account.member(),
            today.minusDays(5),
            today.plusDays(5),
            3,
            SubscriptionStatus.ACTIVE,
            0
        );

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.entryQuota").value(10))
            .andExpect(jsonPath("$.remainingEntries").value(0));
    }

    @Test
    void reportsExpiredMembershipsAndTheirRemainingEntryBalance() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createSubscription(
            account.member(),
            today.minusDays(40),
            today.minusDays(10),
            3,
            SubscriptionStatus.ACTIVE,
            2
        );

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptionId").value(subscription.getId()))
            .andExpect(jsonPath("$.status").value("EXPIRED"))
            .andExpect(jsonPath("$.endDate").value(subscription.getEndDate().toString()))
            .andExpect(jsonPath("$.remainingEntries").value(2));
    }

    @Test
    void membershipEndpointIsScopedToTheAuthenticatedMember() throws Exception {
        MemberAccount firstAccount = createMemberAccount();
        MemberAccount secondAccount = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription firstSubscription =
            createActiveSubscription(firstAccount.member(), today);
        MemberSubscription secondSubscription =
            createActiveSubscription(secondAccount.member(), today);

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(firstAccount)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptionId").value(firstSubscription.getId()))
            .andExpect(jsonPath("$.subscriptionId").value(
                org.hamcrest.Matchers.not(secondSubscription.getId())));

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(secondAccount)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subscriptionId").value(secondSubscription.getId()));

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(user("gym_owner1")
                    .authorities(new SimpleGrantedAuthority("GYM_OWNER"))))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/members/me/membership"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void reportsWhenTheAuthenticatedMemberHasNoMembershipHistory() throws Exception {
        MemberAccount account = createMemberAccount();

        mockMvc.perform(get("/api/v1/members/me/membership")
                .with(memberUser(account)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.message")
                .value("Membership history not found with member: '" + account.member().getId() + "'"));
    }

    @Test
    void rejectsMissingOrInvalidInjuryCertificateAndPastStartDate() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", today.toString())
                .param("endDate", today.toString())
                .with(memberUser(account)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("An injury certificate is required"));

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(new MockMultipartFile(
                    "injuryCertificate", "injury.pdf", "application/pdf", "not a pdf".getBytes()))
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", today.toString())
                .param("endDate", today.toString())
                .with(memberUser(account)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("The injury certificate file content does not match its format"));

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", today.minusDays(1).toString())
                .param("endDate", today.minusDays(1).toString())
                .with(memberUser(account)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("A membership freeze cannot start in the past"));
    }

    @Test
    void scheduledFreezeActivatesAndExpiresAtItsSelectedDates() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);
        LocalDate freezeStart = today.plusDays(1);
        LocalDate freezeEnd = today.plusDays(3);

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", freezeStart.toString())
                .param("endDate", freezeEnd.toString())
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.endDate").value(today.plusDays(23).toString()))
            .andExpect(jsonPath("$.freezePeriod.startDate").value(freezeStart.toString()))
            .andExpect(jsonPath("$.freezePeriod.endDate").value(freezeEnd.toString()));

        membershipFreezeService.synchronizeFreezeStatus(account.member().getId(), freezeStart);
        assertThat(subscriptionRepository.findById(subscription.getId()).orElseThrow().getStatus())
            .isEqualTo(SubscriptionStatus.FROZEN);

        membershipFreezeService.synchronizeFreezeStatus(account.member().getId(), freezeEnd.plusDays(1));
        assertThat(subscriptionRepository.findById(subscription.getId()).orElseThrow().getStatus())
            .isEqualTo(SubscriptionStatus.ACTIVE);
    }

    @Test
    void allowsFreezeDatesAfterTheMembershipEnd() throws Exception {
        LocalDate today = LocalDate.now();

        // Starts before the end: the membership is extended by the 6 frozen days
        freezeBetween(today.plusDays(18), today.plusDays(23), today.plusDays(26));
        // Starts after the end: accepted, but nothing is extended
        freezeBetween(today.plusDays(25), today.plusDays(30), today.plusDays(20));
    }

    @Test
    void rejectsFreezesLongerThanThirtyDaysEvenAcrossTwoYears() throws Exception {
        MemberAccount account = createMemberAccount();
        MemberSubscription subscription = createActiveSubscription(account.member(), LocalDate.now());
        LocalDate start = LocalDate.of(LocalDate.now().getYear() + 1, 12, 15);

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", start.toString())
                .param("endDate", start.plusDays(30).toString())
                .with(memberUser(account)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("A membership freeze cannot last more than 30 days"));

        freezeBetween(start, start.plusDays(29), LocalDate.now().plusDays(20));
    }

    private void freezeBetween(LocalDate start, LocalDate end, LocalDate expectedMembershipEnd)
            throws Exception {
        MemberAccount account = createMemberAccount();
        MemberSubscription subscription = createActiveSubscription(account.member(), LocalDate.now());

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", start.toString())
                .param("endDate", end.toString())
                .with(memberUser(account)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.endDate").value(expectedMembershipEnd.toString()))
            .andExpect(jsonPath("$.freezePeriod.endDate").value(end.toString()));
    }

    @Test
    void rejectsRequestsThatExceedTheAnnualThirtyDayLimit() throws Exception {
        MemberAccount account = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription subscription = createActiveSubscription(account.member(), today);
        MembershipFreeze previousFreeze = new MembershipFreeze();
        previousFreeze.setSubscription(subscription);
        previousFreeze.setStartDate(LocalDate.of(today.getYear(), 1, 1));
        previousFreeze.setEndDate(LocalDate.of(today.getYear(), 1, 30));
        previousFreeze.setCertificateName("previous.pdf");
        previousFreeze.setCertificateContentType("application/pdf");
        previousFreeze.setCertificateContent("%PDF-1.4 old".getBytes());
        freezeRepository.save(previousFreeze);

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", subscription.getId().toString())
                .param("startDate", today.toString())
                .param("endDate", today.toString())
                .with(memberUser(account)))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.message")
                .value("The annual limit of 30 freezing days would be exceeded for " + today.getYear()));
    }

    @Test
    void memberCannotFreezeAnotherMembersSubscription() throws Exception {
        MemberAccount account = createMemberAccount();
        MemberAccount otherAccount = createMemberAccount();
        LocalDate today = LocalDate.now();
        MemberSubscription otherSubscription = createActiveSubscription(otherAccount.member(), today);

        mockMvc.perform(multipart("/api/v1/members/me/membership/freezes")
                .file(validInjuryCertificate())
                .param("subscriptionId", otherSubscription.getId().toString())
                .param("startDate", today.toString())
                .param("endDate", today.toString())
                .with(memberUser(account)))
            .andExpect(status().isNotFound());
    }

    private MemberSubscription createActiveSubscription(Member member, LocalDate today) {
        return createSubscription(
            member,
            today.minusDays(10),
            today.plusDays(20),
            1,
            SubscriptionStatus.ACTIVE,
            null
        );
    }

    private MemberSubscription createSubscription(
            Member member,
            LocalDate startDate,
            LocalDate endDate,
            Integer tierId,
            SubscriptionStatus status,
            Integer remainingEntries) {
        MemberSubscription subscription = new MemberSubscription();
        subscription.setMember(member);
        subscription.setTier(tierRepository.findById(tierId).orElseThrow());
        subscription.setStartDate(startDate);
        subscription.setEndDate(endDate);
        subscription.setStatus(status);
        subscription.setRemainingEntries(remainingEntries);
        subscription.setFrozenDaysUsed(0);
        return subscriptionRepository.save(subscription);
    }

    private MemberAccount createMemberAccount() {
        String username = "freeze-member-" + UUID.randomUUID();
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

    private MockMultipartFile validInjuryCertificate() {
        return new MockMultipartFile(
            "injuryCertificate",
            "injury.pdf",
            "application/pdf",
            "%PDF-1.4 supporting medical evidence".getBytes()
        );
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor memberUser(MemberAccount account) {
        return user(account.username()).authorities(new SimpleGrantedAuthority("MEMBER"));
    }

    private record MemberAccount(Member member, String username) {
    }
}
