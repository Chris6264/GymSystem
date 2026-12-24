package com.epam.training.infrastructure.security;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
class BCryptPasswordEncoderAdapterTest {
    private final BCryptPasswordEncoderAdapter encoder=new BCryptPasswordEncoderAdapter(new BCryptPasswordEncoder(12));
    @Test void encodedPasswordMatchesOnlyCorrectRawPassword() { String hash=encoder.encode("Password12"); assertNotEquals("Password12",hash); assertTrue(encoder.matches("Password12",hash)); assertFalse(encoder.matches("WrongPassword",hash)); }
    @Test void usesRandomSalt() { assertNotEquals(encoder.encode("Password12"),encoder.encode("Password12")); }
}
