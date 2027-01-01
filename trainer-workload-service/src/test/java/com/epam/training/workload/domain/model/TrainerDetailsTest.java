package com.epam.training.workload.domain.model;

import com.epam.training.workload.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class TrainerDetailsTest {

    @Test
    void shouldCreateValidTrainerDetails() {
        var trainer = new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

        assertEquals("Jane.Smith", trainer.username());
        assertEquals("Jane", trainer.firstName());
        assertEquals("Smith", trainer.lastName());
        assertTrue(trainer.active());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectInvalidUsername(String username) {
        assertThrows(ValidationException.class,
                () -> new TrainerDetails(username, "Jane", "Smith", true));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectInvalidFirstName(String firstName) {
        assertThrows(ValidationException.class,
                () -> new TrainerDetails("Jane.Smith", firstName, "Smith", true));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectInvalidLastName(String lastName) {
        assertThrows(ValidationException.class,
                () -> new TrainerDetails("Jane.Smith", "Jane", lastName, true));
    }
}