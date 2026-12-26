package org.springframework.samples.fitslot.instructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInstructorRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank String city,
        @NotBlank @Email String email,
        @NotBlank String username,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Integer gymId) {
}
