package org.springframework.samples.fitslot.medicalcertificate;

import org.springframework.security.core.Authentication;
import org.springframework.samples.fitslot.member.Member;
import org.springframework.samples.fitslot.member.MemberService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members/me/medical-certificate")
public class MemberMedicalCertificateController {

    private final MedicalCertificateService certificateService;
    private final MemberService memberService;

    public MemberMedicalCertificateController(
            MedicalCertificateService certificateService,
            MemberService memberService) {
        this.certificateService = certificateService;
        this.memberService = memberService;
    }

    @GetMapping
    public MedicalCertificateResponse findMyCertificate(Authentication authentication) {
        Member member = memberService.findByUsername(authentication.getName());
        MedicalCertificate certificate = certificateService.findLatest(member.getId());

        if (certificate == null) {
            return new MedicalCertificateResponse(
                null,
                member.getId(),
                null,
                null,
                CertificateValidity.MISSING
            );
        }

        return new MedicalCertificateResponse(
            certificate.getId(),
            member.getId(),
            certificate.getIssueDate(),
            certificate.getExpiryDate(),
            certificateService.getValidity(certificate)
        );
    }
}
