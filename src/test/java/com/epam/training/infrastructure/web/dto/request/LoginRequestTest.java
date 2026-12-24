package com.epam.training.infrastructure.web.dto.request;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LoginRequestTest {

    @Test
    void toStringDoesNotExposePassword() {
        var request = new LoginRequest("John.Smith", "secret-raw");

        assertFalse(request.toString().contains("secret-raw"));
    }
}