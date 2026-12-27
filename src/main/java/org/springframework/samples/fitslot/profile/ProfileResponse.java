package org.springframework.samples.fitslot.profile;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Fields that do not apply to the user's role are null and left out of the JSON. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProfileResponse(
        String username,
        String role,
        String name,
        String email,
        String telephone,
        String status,
        String city,
        List<String> gyms) {
}
