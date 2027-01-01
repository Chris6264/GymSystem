package com.epam.training.domain.service;
import com.epam.training.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
class PasswordValidationServiceTest {
    private final String current="Password12";
    @Test void acceptsNewPassword() { assertDoesNotThrow(()->PasswordValidationService.validatePasswordChange(current,"NewPassword12")); }
    @Test void rejectsSamePassword() { assertThrows(ValidationException.class,()->PasswordValidationService.validatePasswordChange(current,current)); }
    @Test void rejectsBlankAndShortPassword() { assertThrows(ValidationException.class,()->PasswordValidationService.validatePasswordChange(current," ")); assertThrows(ValidationException.class,()->PasswordValidationService.validatePasswordChange(current,"short")); }
    @Test void rejectsNullPassword() { assertThrows(ValidationException.class,()->PasswordValidationService.validatePasswordChange(current,null)); }
    @Test void enforcesBcryptByteLimit() { assertDoesNotThrow(()->PasswordValidationService.validatePasswordChange(current,"é".repeat(36))); assertThrows(ValidationException.class,()->PasswordValidationService.validatePasswordChange(current,"é".repeat(37))); }
}
