package com.epam.training.application.service;

import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.UserRole;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.application.port.out.PasswordEncoder;
import com.epam.training.application.dto.UserCredentials;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.anyLong;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock UserDao userDao;
    @Mock TrainerDao trainerDao;
    @Mock TraineeDao traineeDao;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks AuthenticationService service;

    private final String username = "John.Smith", password = "Password12", hash = "stored-hash", next = "NewPassword12";

    private void matchingUser(boolean active) {
        when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L, username, hash, active)));
        when(passwordEncoder.matches(password, hash)).thenReturn(true);
    }

    @Test
    void trainerAuthenticates() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);

        assertTrue(service.authenticateTrainer(username, password));
    }

    @Test
    void traineeAuthenticates() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        assertTrue(service.authenticateTrainee(username, password));
    }

    @Test
    void inactiveTrainerCannotAuthenticate() {
        matchingUser(false);

        assertFalse(service.authenticateTrainer(username, password));
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void inactiveTraineeCannotAuthenticate() {
        matchingUser(false);

        assertFalse(service.authenticateTrainee(username, password));
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void genericAuthenticationRejectsInactiveUser() {
        matchingUser(false);

        var exception = assertThrows(AuthenticationException.class, () -> service.authenticate(username, password));

        assertEquals("Invalid credentials", exception.getMessage());
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void inactiveTraineeCanAuthenticateForReactivation() {
        matchingUser(false);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        var result = service.authenticateForReactivation(username, password);

        assertEquals(1L, result.userId());
        assertEquals(username, result.username());
        assertEquals(UserRole.TRAINEE, result.role());
        assertFalse(result.active());
    }

    @Test
    void inactiveTrainerCanAuthenticateForReactivation() {
        matchingUser(false);
        when(trainerDao.existsByUsername(username)).thenReturn(true);

        var result = service.authenticateForReactivation(username, password);

        assertEquals(1L, result.userId());
        assertEquals(username, result.username());
        assertEquals(UserRole.TRAINER, result.role());
        assertFalse(result.active());
    }

    @Test
    void activeUserCanAuthenticateForReactivation() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);

        var result = service.authenticateForReactivation(username, password);

        assertTrue(result.active());
        assertEquals(UserRole.TRAINER, result.role());
    }

    @Test
    void reactivationRejectsWrongPassword() {
        when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L, username, hash, false)));
        when(passwordEncoder.matches(password, hash)).thenReturn(false);

        assertThrows(AuthenticationException.class, () -> service.authenticateForReactivation(username, password));
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void reactivationRejectsMissingUser() {
        when(userDao.selectByUsername(username)).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class, () -> service.authenticateForReactivation(username, password));
        verifyNoInteractions(passwordEncoder, trainerDao, traineeDao);
    }

    @Test
    void reactivationRejectsInvalidInput() {
        assertThrows(AuthenticationException.class, () -> service.authenticateForReactivation(null, password));
        assertThrows(AuthenticationException.class, () -> service.authenticateForReactivation(username, null));

        verifyNoInteractions(userDao, passwordEncoder, trainerDao, traineeDao);
    }

    @Test
    void incorrectRoleRejected() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        assertFalse(service.authenticateTrainer(username, password));
    }

    @Test
    void missingUserRejected() {
        when(userDao.selectByUsername(username)).thenReturn(Optional.empty());

        assertFalse(service.authenticateTrainee(username, password));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void wrongPasswordRejected() {
        when(userDao.selectByUsername(username)).thenReturn(Optional.of(new UserCredentials(1L, username, hash, true)));

        assertFalse(service.authenticateTrainer(username, password));
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void invalidInputRejectedBeforeLookup() {
        assertFalse(service.authenticateTrainer(null, password));
        assertFalse(service.authenticateTrainer(" ", password));
        assertFalse(service.authenticateTrainee(username, null));
        assertFalse(service.authenticateTrainee(username, " "));
        assertFalse(service.authenticateTrainee(username, "é".repeat(37)));

        verifyNoInteractions(userDao);
    }

    @Test
    void changeTrainerPasswordEncodesAndUpdatesById() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);
        when(passwordEncoder.encode(next)).thenReturn("new-hash");

        service.changeTrainerPassword(username, password, next);

        verify(userDao).updatePassword(1L, "new-hash");
    }

    @Test
    void changeTraineePasswordEncodesAndUpdatesById() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);
        when(passwordEncoder.encode(next)).thenReturn("new-hash");

        service.changeTraineePassword(username, password, next);

        verify(userDao).updatePassword(1L, "new-hash");
    }

    @Test
    void changePasswordRejectsWrongCredentials() {
        when(userDao.selectByUsername(username)).thenReturn(Optional.empty());

        assertThrows(AuthenticationException.class, () -> service.changeTraineePassword(username, password, next));
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void changePasswordRejectsSamePassword() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        assertThrows(ValidationException.class, () -> service.changeTraineePassword(username, password, password));
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void changePasswordRejectsShortPassword() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);

        assertThrows(ValidationException.class, () -> service.changeTrainerPassword(username, password, "short"));
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void inactiveUserCannotChangePassword() {
        matchingUser(false);

        assertThrows(AuthenticationException.class, () -> service.changePassword(username, password, next));

        verify(passwordEncoder, never()).encode(anyString());
        verify(userDao, never()).updatePassword(anyLong(), anyString());
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void inactiveTrainerCannotChangePassword() {
        matchingUser(false);

        assertThrows(AuthenticationException.class, () -> service.changeTrainerPassword(username, password, next));

        verify(passwordEncoder, never()).encode(anyString());
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void inactiveTraineeCannotChangePassword() {
        matchingUser(false);

        assertThrows(AuthenticationException.class, () -> service.changeTraineePassword(username, password, next));

        verify(passwordEncoder, never()).encode(anyString());
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void genericAuthenticationReturnsIdentityRoleAndActiveFlag() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        var result = service.authenticate(username, password);

        assertEquals(1L, result.userId());
        assertEquals(username, result.username());
        assertEquals(UserRole.TRAINEE, result.role());
        assertTrue(result.active());

        verify(passwordEncoder).matches(password, hash);
    }

    @Test
    void genericAuthenticationRejectsMissingRole() {
        matchingUser(true);

        assertThrows(IllegalStateException.class, () -> service.authenticate(username, password));
    }

    @Test
    void genericAuthenticationRejectsAmbiguousRole() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.authenticate(username, password));
    }

    @Test
    void genericPasswordChangeEncodesAndUpdates() {
        matchingUser(true);
        when(trainerDao.existsByUsername(username)).thenReturn(true);
        when(passwordEncoder.encode(next)).thenReturn("new-hash");

        service.changePassword(username, password, next);

        verify(userDao).updatePassword(1L, "new-hash");
    }

    @Test
    void roleSpecificPasswordChangeRejectsWrongRole() {
        matchingUser(true);
        when(traineeDao.existsByUsername(username)).thenReturn(true);

        assertThrows(AuthorizationException.class, () -> service.changeTrainerPassword(username, password, next));
        verify(userDao, never()).updatePassword(anyLong(), anyString());
    }
}