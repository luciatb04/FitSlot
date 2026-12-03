package org.springframework.samples.fitslot.medicalcertificate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.samples.fitslot.auth.AuthService;
import org.springframework.samples.fitslot.auth.payload.request.SignupRequest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberRepository;
import org.springframework.samples.fitslot.member.MemberRequest;
import org.springframework.samples.fitslot.member.MemberService;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class MedicalCertificateControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MemberService memberService;

    @Autowired
    private AuthService authService;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private MedicalCertificateRepository certificateRepository;

    @Test
    @WithMockUser(authorities = "RECEPTIONIST")
    void createsAndListsCertificateHistoryNewestFirst() throws Exception {
        Member member = createMember();
        LocalDate today = LocalDate.now();
        MedicalCertificateRequest older = new MedicalCertificateRequest(today.minusDays(20), today.plusDays(20));
        MvcResult olderResult = mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(older)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.memberId").value(member.getId()))
            .andExpect(jsonPath("$.validity").value("VALID"))
            .andReturn();

        MedicalCertificateRequest latest = new MedicalCertificateRequest(today.minusDays(1), today.plusDays(10));
        mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(latest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.validity").value("VALID"));

        mockMvc.perform(get(baseUrl(member)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].issueDate").value(today.minusDays(1).toString()))
            .andExpect(jsonPath("$[1].issueDate").value(today.minusDays(20).toString()));

        Integer olderId = objectMapper.readTree(olderResult.getResponse().getContentAsString())
            .get("id").asInt();
        assertThat(certificateRepository.findById(olderId)).isPresent();
    }

    @Test
    @WithMockUser(authorities = "RECEPTIONIST")
    void rejectsFutureIssueDateAndExpiryBeforeIssueDate() throws Exception {
        Member member = createMember();
        LocalDate today = LocalDate.now();

        mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new MedicalCertificateRequest(today.plusDays(1), today.plusDays(30)))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Issue date cannot be in the future"));

        mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new MedicalCertificateRequest(today, today.minusDays(1)))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Expiry date must be on or after issue date"));
    }

    @Test
    @WithMockUser(authorities = "RECEPTIONIST")
    void marksCertificateExpiredWhenExpiryDateIsBeforeToday() throws Exception {
        Member member = createMember();
        LocalDate today = LocalDate.now();

        mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new MedicalCertificateRequest(today.minusDays(20), today.minusDays(1)))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.validity").value("EXPIRED"));
    }

    @Test
    void memberCanOnlyViewTheirOwnCertificateAndExpiryDateIsInclusive() throws Exception {
        MemberAccount account = createMemberAccount();
        MemberAccount otherAccount = createMemberAccount();
        LocalDate today = LocalDate.now();
        createCertificate(account.member(), today.minusDays(30), today);
        createCertificate(otherAccount.member(), today.minusDays(30), today.plusDays(30));

        mockMvc.perform(get("/api/v1/members/me/medical-certificate")
                .with(user(account.username()).authorities(new SimpleGrantedAuthority("MEMBER"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(account.member().getId()))
            .andExpect(jsonPath("$.issueDate").value(today.minusDays(30).toString()))
            .andExpect(jsonPath("$.expiryDate").value(today.toString()))
            .andExpect(jsonPath("$.validity").value("VALID"));

        mockMvc.perform(get(baseUrl(otherAccount.member()))
                .with(user(account.username()).authorities(new SimpleGrantedAuthority("MEMBER"))))
            .andExpect(status().isForbidden());
    }

    @Test
    void reportsMissingCertificateWithoutReturningAnError() throws Exception {
        MemberAccount account = createMemberAccount();

        mockMvc.perform(get("/api/v1/members/me/medical-certificate")
                .with(user(account.username()).authorities(new SimpleGrantedAuthority("MEMBER"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(account.member().getId()))
            .andExpect(jsonPath("$.id").doesNotExist())
            .andExpect(jsonPath("$.issueDate").doesNotExist())
            .andExpect(jsonPath("$.expiryDate").doesNotExist())
            .andExpect(jsonPath("$.validity").value("MISSING"));
    }

    @Test
    void seededMemberAccountCanViewItsLinkedCertificate() throws Exception {
        mockMvc.perform(get("/api/v1/members/me/medical-certificate")
                .with(user("member1").authorities(new SimpleGrantedAuthority("MEMBER"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.memberId").value(1))
            .andExpect(jsonPath("$.expiryDate").value("2027-01-01"))
            .andExpect(jsonPath("$.validity").value("VALID"));
    }

    @Test
    @WithMockUser(authorities = "RECEPTIONIST")
    void updatesExistingCertificateDatesWithoutCreatingAnotherRecord() throws Exception {
        Member member = createMember();
        LocalDate today = LocalDate.now();
        MvcResult createdResult = mockMvc.perform(post(baseUrl(member))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new MedicalCertificateRequest(today.minusDays(10), today.plusDays(10)))))
            .andExpect(status().isCreated())
            .andReturn();
        int certificateId = objectMapper.readTree(createdResult.getResponse().getContentAsString())
            .get("id").asInt();

        mockMvc.perform(put(baseUrl(member) + "/" + certificateId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new MedicalCertificateRequest(today.minusDays(8), today.plusDays(20)))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(certificateId))
            .andExpect(jsonPath("$.expiryDate").value(today.plusDays(20).toString()));

        assertThat(certificateRepository.findByMember_IdOrderByIssueDateDescIdDesc(member.getId()))
            .hasSize(1);
    }

    @Test
    @WithMockUser(authorities = "MEMBER")
    void deniesCertificateManagementToMembers() throws Exception {
        Member member = createMember();
        mockMvc.perform(get(baseUrl(member)))
            .andExpect(status().isForbidden());
    }

    private Member createMember() {
        String email = "certificate-" + UUID.randomUUID() + "@example.com";
        return memberService.create(new MemberRequest("Ada", "Lovelace", email, null));
    }

    private MemberAccount createMemberAccount() {
        String username = "certificate-member-" + UUID.randomUUID();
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

    private MedicalCertificate createCertificate(Member member, LocalDate issueDate, LocalDate expiryDate) {
        MedicalCertificate certificate = new MedicalCertificate();
        certificate.setMember(member);
        certificate.setIssueDate(issueDate);
        certificate.setExpiryDate(expiryDate);
        return certificateRepository.save(certificate);
    }

    private String baseUrl(Member member) {
        return "/api/v1/members/" + member.getId() + "/medical-certificates";
    }

    private record MemberAccount(Member member, String username) {
    }
}
