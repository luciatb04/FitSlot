package org.springframework.samples.fitslot.memberquestion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberQuestionAnswerRequest(
        @NotBlank
        @Size(max = 2000)
        String answer) {
}
