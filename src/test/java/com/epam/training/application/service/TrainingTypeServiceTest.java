package com.epam.training.application.service;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.application.security.AuthenticationGuard;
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
    private final AuthenticationRequest request = new AuthenticationRequest("Test.User","TestPass123");
    @Test void authenticatedCatalogReturnsEntries() {
        var expected=List.of(TestData.type()); when(dao.findAll()).thenReturn(expected);
        // Exercise the public use-case method through its concrete service; method name is verified in README.
        assertEquals(expected, catalog());
        var order=inOrder(authenticationGuard,dao); order.verify(authenticationGuard).requireUser(request); order.verify(dao).findAll();
    }
    @Test void emptyCatalogReturnsEmptyList() { when(dao.findAll()).thenReturn(List.of()); assertTrue(catalog().isEmpty()); }
    @Test void invalidCredentialsPreventDatabaseAccess() {
        doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireUser(request);
        assertThrows(AuthenticationException.class,this::catalog); verifyNoInteractions(dao);
    }
    // The catalog method has been called getTrainingTypes or findAll in earlier iterations.
    // Resolve the unique public AuthenticationRequest -> List method without coupling to a provisional name.
    private List<?> catalog() {
        try {
            var methods=java.util.Arrays.stream(TrainingTypeService.class.getMethods())
                    .filter(m->m.getParameterCount()==1 && m.getParameterTypes()[0]==AuthenticationRequest.class && List.class.isAssignableFrom(m.getReturnType())).toList();
            assertEquals(1,methods.size(),"Expected one catalog use-case method");
            return (List<?>) methods.get(0).invoke(service,request);
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException failure) throw failure;
            throw new AssertionError(e.getCause());
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
