package org.springframework.samples.fitslot.membership;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

public interface MembershipFreezeRepository extends CrudRepository<MembershipFreeze, Integer> {

    List<MembershipFreeze> findBySubscription_Member_Id(Integer memberId);

    List<MembershipFreeze> findBySubscription_IdOrderByStartDateDesc(Integer subscriptionId);

    Optional<MembershipFreeze> findFirstBySubscription_IdOrderByEndDateDesc(Integer subscriptionId);
}
