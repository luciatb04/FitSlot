package org.springframework.samples.fitslot.memberquestion;

import java.time.LocalDateTime;

public record MemberQuestionResponse(
        Integer id,
        String question,
        MemberQuestionStatus status,
        String answer,
        LocalDateTime submittedAt,
        LocalDateTime answeredAt) {

    public static MemberQuestionResponse fromEntity(
            MemberQuestion memberQuestion) {
        return new MemberQuestionResponse(
                memberQuestion.getId(),
                memberQuestion.getQuestion(),
                memberQuestion.getStatus(),
                memberQuestion.getAnswer(),
                memberQuestion.getSubmittedAt(),
                memberQuestion.getAnsweredAt());
    }
}
