package org.springframework.samples.fitslot.memberquestion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberQuestionRequest(
        @NotBlank
        @Size(max = 1000)
        String question) {
}
