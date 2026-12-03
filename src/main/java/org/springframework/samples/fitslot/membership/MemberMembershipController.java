package org.springframework.samples.fitslot.membership;

import java.time.LocalDate;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/members/me/membership")
public class MemberMembershipController {

    private final MembershipFreezeService membershipFreezeService;

    public MemberMembershipController(MembershipFreezeService membershipFreezeService) {
        this.membershipFreezeService = membershipFreezeService;
    }

    @GetMapping
    public MemberMembershipResponse getMyMembership(Authentication authentication) {
        return membershipFreezeService.findMyMembership(authentication.getName());
    }

    @PostMapping("/freezes")
    public MemberMembershipResponse freezeMyMembership(
            Authentication authentication,
            @RequestParam Integer subscriptionId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam(value = "injuryCertificate", required = false) MultipartFile injuryCertificate) {
        return membershipFreezeService.freeze(
            authentication.getName(),
            subscriptionId,
            startDate,
            endDate,
            injuryCertificate
        );
    }
}
