package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.dto.UserCredentials;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.port.out.UserAuthenticator;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordChangeServiceTest {

    @Mock UserDao userDao;
    @Mock UserAuthenticator userAuthenticator;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks PasswordChangeService service;

    private final AuthenticatedUser user = new AuthenticatedUser(
            1L, "Test.User", UserRole.TRAINEE, true, 3L
    );

    private final UserCredentials stored = new UserCredentials(
            1L, "Test.User", "current-password-hash", true, 3L
    );

    private final String currentPassword = "CurrentPass123!";
    private final String newPassword = "NewSecretPass123!";

    private void mockStoredUser() {
        when(userDao.selectByUsername(user.username())).thenReturn(Optional.of(stored));
    }

    private void mockValidCredentials() {
        mockStoredUser();
        when(userAuthenticator.authenticate(user.username(), currentPassword)).thenReturn(user);
    }

    @Test
    void validCredentialsChangePassword() {
        mockValidCredentials();

        when(passwordEncoder.encode(newPassword)).thenReturn("new-password-hash");

        when(userDao.updatePasswordIfCurrent(
                user.userId(), stored.tokenVersion(), stored.password(), "new-password-hash"
        )).thenReturn(true);

        service.changePassword(user, currentPassword, newPassword);

        var order = inOrder(userDao, userAuthenticator, passwordEncoder);

        order.verify(userDao).selectByUsername(user.username());
        order.verify(userAuthenticator).authenticate(user.username(), currentPassword);
        order.verify(passwordEncoder).encode(newPassword);

        order.verify(userDao).updatePasswordIfCurrent(
                user.userId(), stored.tokenVersion(), stored.password(), "new-password-hash"
        );
    }

    @Test
    void invalidCurrentPasswordPreventsMutation() {
        mockStoredUser();

        when(userAuthenticator.authenticate(user.username(), currentPassword))
                .thenThrow(new AuthenticationException("Invalid credentials"));

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(user, currentPassword, newPassword));

        verifyNoInteractions(passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }

    @Test
    void samePasswordIsRejected() {
        mockValidCredentials();

        assertThrows(ValidationException.class,
                () -> service.changePassword(user, currentPassword, currentPassword));

        verifyNoInteractions(passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }

    @Test
    void invalidNewPasswordIsRejected() {
        mockValidCredentials();

        assertThrows(ValidationException.class,
                () -> service.changePassword(user, currentPassword, "short"));

        verifyNoInteractions(passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }

    @Test
    void concurrentPasswordChangeIsRejected() {
        mockValidCredentials();

        when(passwordEncoder.encode(newPassword)).thenReturn("new-password-hash");

        when(userDao.updatePasswordIfCurrent(
                user.userId(), stored.tokenVersion(), stored.password(), "new-password-hash"
        )).thenReturn(false);

        assertThrows(ConflictException.class,
                () -> service.changePassword(user, currentPassword, newPassword));
    }

    @Test
    void missingAuthenticatedUserIsRejected() {
        assertThrows(AuthenticationException.class,
                () -> service.changePassword(null, currentPassword, newPassword));

        verifyNoInteractions(userDao, userAuthenticator, passwordEncoder);
    }

    @Test
    void inactiveUserIsRejected() {
        var inactive = new AuthenticatedUser(
                user.userId(), user.username(), user.role(), false, user.tokenVersion()
        );

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(inactive, currentPassword, newPassword));

        verifyNoInteractions(userDao, userAuthenticator, passwordEncoder);
    }

    @Test
    void mismatchedUserIdentityIsRejected() {
        mockStoredUser();

        var other = new AuthenticatedUser(
                2L, user.username(), user.role(), true, user.tokenVersion()
        );

        when(userAuthenticator.authenticate(user.username(), currentPassword)).thenReturn(other);

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(user, currentPassword, newPassword));

        verifyNoInteractions(passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }

    @Test
    void outdatedTokenVersionIsRejectedBeforeReauthentication() {
        mockStoredUser();

        var outdated = new AuthenticatedUser(
                user.userId(), user.username(), user.role(), true, 2L
        );

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(outdated, currentPassword, newPassword));

        verifyNoInteractions(userAuthenticator, passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }

    @Test
    void tokenVersionChangedDuringReauthenticationIsRejected() {
        mockStoredUser();

        var verified = new AuthenticatedUser(
                user.userId(), user.username(), user.role(), true, 4L
        );

        when(userAuthenticator.authenticate(user.username(), currentPassword)).thenReturn(verified);

        assertThrows(AuthenticationException.class,
                () -> service.changePassword(user, currentPassword, newPassword));

        verifyNoInteractions(passwordEncoder);

        verify(userDao, never()).updatePasswordIfCurrent(
                anyLong(), anyLong(), anyString(), anyString()
        );
    }
}