package org.springframework.samples.fitslot.membership;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.http.HttpStatus;
import org.springframework.samples.fitslot.member.MemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MemberRemainingPassesService {

    private static final String NO_ACTIVE_ENTRY_SUBSCRIPTION =
        "Member does not have an active pay-per-visit subscription";

    private final MemberService memberService;
    private final MemberSubscriptionRepository subscriptionRepository;
    private final Clock clock;

    public MemberRemainingPassesService(
            MemberService memberService,
            MemberSubscriptionRepository subscriptionRepository,
            Clock clock) {
        this.memberService = memberService;
        this.subscriptionRepository = subscriptionRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MemberRemainingPassesResponse findRemainingPasses(Integer memberId) {
        var member = memberService.findById(memberId);
        LocalDate today = LocalDate.now(clock);

        MemberSubscription subscription = subscriptionRepository
            .findByMember_IdAndStatusOrderByEndDateDesc(memberId, SubscriptionStatus.ACTIVE)
            .stream()
            .filter(candidate -> !candidate.getStartDate().isAfter(today)
                && !candidate.getEndDate().isBefore(today))
            .filter(candidate -> candidate.getTier().getEntryQuota() != null)
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.CONFLICT,
                NO_ACTIVE_ENTRY_SUBSCRIPTION
            ));

        Integer totalPasses = subscription.getTier().getEntryQuota();
        Integer remainingPasses = subscription.getRemainingEntries();
        if (remainingPasses == null || remainingPasses > totalPasses) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Remaining passes are not configured correctly for this subscription"
            );
        }

        return new MemberRemainingPassesResponse(
            member.getId(),
            subscription.getId(),
            subscription.getTier().getName(),
            totalPasses,
            remainingPasses
        );
    }
}
