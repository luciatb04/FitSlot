package org.springframework.samples.fitslot.notification;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;

public interface MemberNotificationRepository
        extends CrudRepository<MemberNotification, Integer> {

    List<MemberNotification> findByMember_IdOrderByCreatedAtDescIdDesc(
            Integer memberId);

    Optional<MemberNotification> findByIdAndMember_Id(
            Integer notificationId,
            Integer memberId);
}
