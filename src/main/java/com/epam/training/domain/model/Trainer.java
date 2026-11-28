package com.epam.training.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter @Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Trainer extends User {

    private Long trainerId;
    private TrainingType specialization;

    public Trainer(Long userId, String firstName, String lastName, String userName, String password, boolean active, Long trainerId, TrainingType specialization) {
        super(userId, firstName, lastName, userName, password, active);
        this.trainerId = trainerId;
        this.specialization = specialization;
    }
}