package com.epam.training.infrastructure.web.dto;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class WebSensitiveDtoTest {
    @Test void changePasswordToStringRedactsSecret() { assertFalse(new ChangePasswordRequest("LOG_SECRET_123").toString().contains("LOG_SECRET_123")); }
    @Test void registrationToStringRedactsInitialPassword() { assertFalse(new RegistrationResponse("Test.User","LOG_SECRET_456").toString().contains("LOG_SECRET_456")); }
}
