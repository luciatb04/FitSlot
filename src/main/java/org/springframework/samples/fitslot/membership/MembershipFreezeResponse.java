package org.springframework.samples.fitslot.membership;

import java.time.LocalDate;

public record MembershipFreezeResponse(
    Integer id,
    LocalDate startDate,
    LocalDate endDate
) {
}
