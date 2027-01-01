package com.epam.training.infrastructure.security;

import com.epam.training.application.dto.UserCredentials;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.port.out.UserDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymUserDetailsServiceTest {

    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD_HASH = "stored-password-hash";

    @Mock
    private UserDao userDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TraineeDao traineeDao;

    @InjectMocks
    private GymUserDetailsService service;

    private void configureUser(boolean active, boolean trainer, boolean trainee) {
        when(userDao.selectByUsername(USERNAME)).thenReturn(
                Optional.of(new UserCredentials(1L, USERNAME, PASSWORD_HASH, active))
        );

        when(trainerDao.existsByUsername(USERNAME)).thenReturn(trainer);
        when(traineeDao.existsByUsername(USERNAME)).thenReturn(trainee);
    }

    @Test
    void shouldLoadActiveTrainer() {
        configureUser(true, true, false);

        var user = service.loadUserByUsername(USERNAME);

        assertEquals(USERNAME, user.getUsername());
        assertEquals(PASSWORD_HASH, user.getPassword());
        assertTrue(user.isEnabled());
        assertEquals(1, user.getAuthorities().size());
        assertTrue(user.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_TRAINER")));
    }

    @Test
    void shouldLoadActiveTrainee() {
        configureUser(true, false, true);

        var user = service.loadUserByUsername(USERNAME);

        assertEquals(USERNAME, user.getUsername());
        assertEquals(PASSWORD_HASH, user.getPassword());
        assertTrue(user.isEnabled());
        assertEquals(1, user.getAuthorities().size());
        assertTrue(user.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_TRAINEE")));
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        when(userDao.selectByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserByUsername(USERNAME));

        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void shouldDisableInactiveUserForNormalAuthentication() {
        configureUser(false, true, false);

        var user = service.loadUserByUsername(USERNAME);

        assertFalse(user.isEnabled());
    }

    @Test
    void shouldLoadInactiveUserForStatusChange() {
        configureUser(false, false, true);

        var user = service.loadUserForStatusChange(USERNAME);

        assertTrue(user.isEnabled());
        assertEquals(USERNAME, user.getUsername());
    }

    @Test
    void shouldLoadActiveUserForStatusChange() {
        configureUser(true, true, false);

        assertTrue(service.loadUserForStatusChange(USERNAME).isEnabled());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRejectUserWithoutExactlyOneRole(boolean exists) {
        configureUser(true, exists, exists);

        var exception = assertThrows(IllegalStateException.class,
                () -> service.loadUserByUsername(USERNAME));

        assertEquals("User must have exactly one role", exception.getMessage());
    }

    @Test
    void shouldThrowWhenUserDoesNotExistForStatusChange() {
        when(userDao.selectByUsername(USERNAME)).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> service.loadUserForStatusChange(USERNAME));

        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void shouldPreserveAuthenticatedUserIdentity() {

        configureUser(true, true, false);

        var principal = assertInstanceOf(
                GymPrincipal.class, service.loadUserByUsername(USERNAME));

        var user = principal.getAuthenticatedUser();

        assertEquals(1L, user.userId());
        assertEquals(USERNAME, user.username());
        assertEquals("TRAINER", user.role().name());
        assertTrue(user.active());
    }

    @Test
    void shouldPreserveRealInactiveStatusForReactivation() {

        configureUser(false, false, true);

        var principal = assertInstanceOf(
                GymPrincipal.class, service.loadUserForStatusChange(USERNAME));

        assertTrue(principal.isEnabled());
        assertFalse(principal.getAuthenticatedUser().active());
    }
}