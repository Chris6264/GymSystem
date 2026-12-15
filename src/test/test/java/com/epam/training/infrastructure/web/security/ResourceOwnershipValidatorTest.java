package com.epam.training.infrastructure.web.security;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthorizationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ResourceOwnershipValidatorTest {
    private final ResourceOwnershipValidator validator = new ResourceOwnershipValidator();
    private final AuthenticationRequest request = new AuthenticationRequest("Jane.Smith", "test-password");
    @Test void ownerIsAllowed() { assertDoesNotThrow(() -> validator.validate(request, "Jane.Smith")); }
    @Test void otherUserIsDenied() { assertThrows(AuthorizationException.class, () -> validator.validate(request, "Other.User")); }
}
