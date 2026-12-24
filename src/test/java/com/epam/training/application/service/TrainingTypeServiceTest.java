package com.epam.training.application.service;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.domain.model.UserRole;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingTypeServiceTest {

    @Mock TrainingTypeDao dao;
    @Mock AuthenticationGuard authenticationGuard;
    @InjectMocks TrainingTypeService service;

    private final AuthenticatedUser user = new AuthenticatedUser(1L, "Test.User", UserRole.TRAINEE, true);

    @Test
    void authenticatedCatalogReturnsEntries() {
        var expected = List.of(TestData.type());
        when(dao.findAll()).thenReturn(expected);

        assertEquals(expected, service.getTrainingTypes(user));

        var order = inOrder(authenticationGuard, dao);
        order.verify(authenticationGuard).requireUser(user);
        order.verify(dao).findAll();
    }

    @Test
    void emptyCatalogReturnsEmptyList() {
        when(dao.findAll()).thenReturn(List.of());

        assertTrue(service.getTrainingTypes(user).isEmpty());
    }

    @Test
    void unauthenticatedUserPreventsDatabaseAccess() {
        doThrow(new AuthenticationException("Authentication required")).when(authenticationGuard).requireUser(null);

        assertThrows(AuthenticationException.class, () -> service.getTrainingTypes(null));

        verifyNoInteractions(dao);
    }

    @Test
    void inactiveUserPreventsDatabaseAccess() {
        var inactiveUser = new AuthenticatedUser(1L, user.username(), UserRole.TRAINEE, false);
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireUser(inactiveUser);

        assertThrows(AuthenticationException.class, () -> service.getTrainingTypes(inactiveUser));

        verifyNoInteractions(dao);
    }
}
