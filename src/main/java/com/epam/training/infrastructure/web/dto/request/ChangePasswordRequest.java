package com.epam.training.infrastructure.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ChangePasswordRequest(@NotBlank String newPassword) {
    @Override
    public String toString(){
        return "ChangePasswordRequest[newPassword=REDACTED]";
    }
}