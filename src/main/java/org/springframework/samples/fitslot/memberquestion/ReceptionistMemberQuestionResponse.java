package org.springframework.samples.fitslot.memberquestion;

import java.time.LocalDateTime;

public record ReceptionistMemberQuestionResponse(
        Integer id,
        Integer memberId,
        String memberName,
        String memberEmail,
        String question,
        MemberQuestionStatus status,
        String answer,
        LocalDateTime submittedAt,
        LocalDateTime answeredAt,
        String answeredBy) {

    public static ReceptionistMemberQuestionResponse fromEntity(
            MemberQuestion memberQuestion) {
        return new ReceptionistMemberQuestionResponse(
                memberQuestion.getId(),
                memberQuestion.getMember().getId(),
                memberQuestion.getMember().getFirstName() + " "
                        + memberQuestion.getMember().getLastName(),
                memberQuestion.getMember().getEmail(),
                memberQuestion.getQuestion(),
                memberQuestion.getStatus(),
                memberQuestion.getAnswer(),
                memberQuestion.getSubmittedAt(),
                memberQuestion.getAnsweredAt(),
                memberQuestion.getAnsweredBy() == null
                        ? null
                        : memberQuestion.getAnsweredBy().getUsername());
    }
}
