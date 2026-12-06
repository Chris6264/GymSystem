package com.epam.training.application.dto;

import java.util.Objects;
import java.util.Set;

public record TrainerAssignmentRequest(Set<String> trainerUsernames) {
    public TrainerAssignmentRequest {
        Objects.requireNonNull(trainerUsernames, "Trainer usernames cannot be null");
        trainerUsernames = Set.copyOf(trainerUsernames);
    }
}