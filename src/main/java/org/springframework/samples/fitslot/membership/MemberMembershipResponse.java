package org.springframework.samples.fitslot.membership;

import java.time.LocalDate;

public record MemberMembershipResponse(
    Integer subscriptionId,
    String tierName,
    SubscriptionStatus status,
    LocalDate startDate,
    LocalDate endDate,
    Integer frozenDaysUsed,
    Integer remainingFreezeDays,
    MembershipFreezeResponse freezePeriod,
    Integer entryQuota,
    Integer remainingEntries
) {
}
