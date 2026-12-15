package com.epam.training.infrastructure.web.security;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.AuthenticationException;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
class AuthenticationArgumentResolverTest {
    private final AuthenticationArgumentResolver resolver=new AuthenticationArgumentResolver(new BasicCredentialsResolver());
    private MethodParameter parameter(int index) throws Exception { return new MethodParameter(getClass().getDeclaredMethod("sample",AuthenticationRequest.class,String.class),index); }
    @SuppressWarnings("unused") private void sample(AuthenticationRequest request,String other) {}
    @Test void onlyAuthenticationDtoIsSupported() throws Exception { assertTrue(resolver.supportsParameter(parameter(0))); assertFalse(resolver.supportsParameter(parameter(1))); }
    @Test void resolvesAuthorizationHeader() throws Exception {
        var request=new MockHttpServletRequest(); request.addHeader("Authorization","Basic "+Base64.getEncoder().encodeToString("Test.User:TestPass123".getBytes(StandardCharsets.UTF_8)));
        assertEquals(new AuthenticationRequest("Test.User","TestPass123"),resolver.resolveArgument(parameter(0),null,new ServletWebRequest(request),null));
    }
    @Test void rejectsMissingAuthorizationHeader() throws Exception { assertThrows(AuthenticationException.class,()->resolver.resolveArgument(parameter(0),null,new ServletWebRequest(new MockHttpServletRequest()),null)); }
}
