package com.epam.training.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated credentials and JWT access token for a newly registered user")
public record RegistrationResponse(
        @Schema(description = "Generated unique username", example = "Daniel.Smith")
        String username,

        @Schema(description = "Generated initial password", format = "password")
        String password,

        @Schema(description = "JWT access token")
        String accessToken,

        @Schema(description = "Authentication token type", example = "Bearer")
        String tokenType,

        @Schema(description = "Access token lifetime in seconds", example = "900")
        long expiresIn
) {
    @Override
    public String toString() {
        return "RegistrationResponse[username=" + username
                + ", password=REDACTED, accessToken=REDACTED"
                + ", tokenType=" + tokenType
                + ", expiresIn=" + expiresIn + "]";
    }
}