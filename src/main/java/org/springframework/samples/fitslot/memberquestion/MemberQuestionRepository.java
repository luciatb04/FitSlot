package org.springframework.samples.fitslot.memberquestion;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

public interface MemberQuestionRepository
        extends CrudRepository<MemberQuestion, Integer> {

    List<MemberQuestion> findByMember_IdOrderBySubmittedAtDescIdDesc(
            Integer memberId);
}
