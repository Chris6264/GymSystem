package com.epam.training.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter @Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Trainer extends User {

    private TrainingType specialization;
    private Long userId;

    public Trainer(String firstName, String lastName, String userName, String password, boolean isActive, TrainingType specialization, Long userId) {
        super(firstName, lastName, userName, password, isActive);
        this.specialization = specialization;
        this.userId = userId;
    }
}