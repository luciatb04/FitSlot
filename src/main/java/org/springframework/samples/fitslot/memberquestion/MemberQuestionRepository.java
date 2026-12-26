package org.springframework.samples.fitslot.memberquestion;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;

public interface MemberQuestionRepository
        extends CrudRepository<MemberQuestion, Integer> {

    List<MemberQuestion> findByMember_IdOrderBySubmittedAtDescIdDesc(
            Integer memberId);

    List<MemberQuestion> findByStatusOrderBySubmittedAtAscIdAsc(
            MemberQuestionStatus status);

    List<MemberQuestion> findAllByOrderBySubmittedAtAscIdAsc();

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT question FROM MemberQuestion question WHERE question.id = :id")
    Optional<MemberQuestion> findByIdForUpdate(@Param("id") Integer id);
}
