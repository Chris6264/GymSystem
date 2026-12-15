package com.epam.training.infrastructure.web.security;
import com.epam.training.application.exception.AuthenticationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
class BasicCredentialsResolverTest {
    private final BasicCredentialsResolver resolver=new BasicCredentialsResolver();
    private String encode(String raw) { return Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8)); }
    @Test void validBasicCredentials() { var credentials=resolver.resolve("Basic "+encode("Test.User:TestPass123")); assertEquals("Test.User",credentials.username()); assertEquals("TestPass123",credentials.password()); }
    @Test void caseInsensitiveSchemeAndColonInPassword() { var credentials=resolver.resolve("bAsIc "+encode("Test.User:Pass:with:colons")); assertEquals("Pass:with:colons",credentials.password()); }
    @Test void utf8Credentials() { var credentials=resolver.resolve("Basic "+encode("Test.User:Contraseña123")); assertEquals("Contraseña123",credentials.password()); }
    @ParameterizedTest @NullAndEmptySource @ValueSource(strings={" ","Bearer abc","Basic","Basic !!!","Basic YWJj","Basic Og==","Basic dXNlcjo=","Basic OnBhc3M="})
    void invalidHeadersRejected(String header) { assertThrows(AuthenticationException.class,()->resolver.resolve(header)); }
}
