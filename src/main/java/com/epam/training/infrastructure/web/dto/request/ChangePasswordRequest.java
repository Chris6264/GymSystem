package com.epam.training.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Request for changing the authenticated user's password")
public record ChangePasswordRequest(
        @NotBlank
        @Schema(description = "Current password", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
        String currentPassword,

        @NotBlank
        @Schema(description = "New password", format = "password", accessMode = Schema.AccessMode.WRITE_ONLY)
        String newPassword
) {
    @Override
    public String toString() {
        return "ChangePasswordRequest[currentPassword=REDACTED, newPassword=REDACTED]";
    }
}