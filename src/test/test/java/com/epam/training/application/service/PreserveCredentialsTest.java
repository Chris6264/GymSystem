package com.epam.training.application.service;

import com.epam.training.domain.model.Trainee;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PreserveCredentialsTest {
    @Test void preservesUsernameAndHashWithoutChangingOtherFields() {
        var existing = new Trainee();
        existing.setUserName("Jane.Smith"); existing.setPassword("existing-hash");
        var updated = new Trainee();
        updated.setFirstName("Changed"); updated.setUserName("Other"); updated.setPassword("other-hash");
        new UserCredentialsService().preserveCredentials(existing, updated);
        assertEquals("Jane.Smith", updated.getUserName());
        assertEquals("existing-hash", updated.getPassword());
        assertEquals("Changed", updated.getFirstName());
    }
}
