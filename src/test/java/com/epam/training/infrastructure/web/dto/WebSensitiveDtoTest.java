package com.epam.training.infrastructure.web.dto;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WebSensitiveDtoTest {
    @Test
    void changePasswordToStringRedactsBothPasswords() {
        var request = new ChangePasswordRequest(
                "SECRET_CURRENT_PASSWORD",
                "SECRET_NEW_PASSWORD"
        );

        assertFalse(request.toString().contains("SECRET_CURRENT_PASSWORD"));
        assertFalse(request.toString().contains("SECRET_NEW_PASSWORD"));
    }    @Test
    void registrationToStringRedactsInitialPasswordAndAccessToken() {
        var response = new RegistrationResponse(
                "Test.User",
                "LOG_SECRET_456",
                "SECRET_ACCESS_TOKEN",
                "Bearer",
                900
        );

        assertFalse(response.toString().contains("LOG_SECRET_456"));
        assertFalse(response.toString().contains("SECRET_ACCESS_TOKEN"));
    }}
