package com.epam.training.domain.service;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
class PasswordValidationServiceTest {
    private final String current="Password12";
    @Test void acceptsNewPassword() { assertDoesNotThrow(()->PasswordValidationService.validatePasswordChange(current,"NewPassword12")); }
    @Test void rejectsSamePassword() { assertThrows(IllegalArgumentException.class,()->PasswordValidationService.validatePasswordChange(current,current)); }
    @Test void rejectsBlankAndShortPassword() { assertThrows(IllegalArgumentException.class,()->PasswordValidationService.validatePasswordChange(current," ")); assertThrows(IllegalArgumentException.class,()->PasswordValidationService.validatePasswordChange(current,"short")); }
    @Test void rejectsNullPassword() { assertThrows(IllegalArgumentException.class,()->PasswordValidationService.validatePasswordChange(current,null)); }
    @Test void enforcesBcryptByteLimit() { assertDoesNotThrow(()->PasswordValidationService.validatePasswordChange(current,"é".repeat(36))); assertThrows(IllegalArgumentException.class,()->PasswordValidationService.validatePasswordChange(current,"é".repeat(37))); }
}
