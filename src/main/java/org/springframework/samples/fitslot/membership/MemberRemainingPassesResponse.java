package org.springframework.samples.fitslot.membership;

public record MemberRemainingPassesResponse(
    Integer memberId,
    Integer subscriptionId,
    String tierName,
    Integer totalPasses,
    Integer remainingPasses
) {
}
