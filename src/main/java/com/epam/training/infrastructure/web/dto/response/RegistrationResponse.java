package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated credentials for a newly registered user")
public record RegistrationResponse(
        @Schema(description = "Generated unique username", example = "Daniel.Smith")
        String username,

        @Schema(description = "Generated initial password", format = "password")
        String password
) {
    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username + ", password=REDACTED]";
    }
}