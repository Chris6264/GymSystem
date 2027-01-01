package com.epam.training.application.dto;

import com.epam.training.domain.exception.ValidationException;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public record TrainerAssignmentRequest(Set<String> trainerUsernames) {
    public TrainerAssignmentRequest {
        if (trainerUsernames == null) throw new ValidationException("Trainer usernames cannot be null");

        trainerUsernames = Collections.unmodifiableSet(new LinkedHashSet<>(trainerUsernames));
    }
}