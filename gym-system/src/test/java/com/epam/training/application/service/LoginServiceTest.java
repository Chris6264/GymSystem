package com.epam.training.application.service;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.AccessTokenIssuer;
import com.epam.training.application.port.out.UserAuthenticator;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceTest {

    @Mock
    private UserAuthenticator userAuthenticator;

    @Mock
    private AccessTokenIssuer accessTokenIssuer;

    @InjectMocks
    private LoginService service;

    private final AuthenticatedUser user = new AuthenticatedUser(1L, "Test.User", UserRole.TRAINER, true);

    @Test
    void shouldAuthenticateUserAndIssueAccessToken() {
        var expected = new AccessToken("test-token", 900);

        when(userAuthenticator.authenticate("Test.User", "TestPass123")).thenReturn(user);
        when(accessTokenIssuer.issue(user)).thenReturn(expected);

        assertSame(expected, service.login("Test.User", "TestPass123"));

        var order = inOrder(userAuthenticator, accessTokenIssuer);

        order.verify(userAuthenticator).authenticate("Test.User", "TestPass123");
        order.verify(accessTokenIssuer).issue(user);
    }

    @Test
    void shouldNotIssueTokenWhenAuthenticationFails() {
        when(userAuthenticator.authenticate("Test.User", "InvalidPassword"))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class, () -> service.login("Test.User", "InvalidPassword"));

        verifyNoInteractions(accessTokenIssuer);
    }
}