package com.epam.training.domain.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import java.time.LocalDate;

@Getter @Setter
@NoArgsConstructor
@ToString(callSuper = true)
public class Trainee extends User {

    private Long traineeId;
    private LocalDate dateOfBirth;
    private String address;

    public Trainee(Long userId, String firstName, String lastName, String userName, String password, boolean active, Long traineeId, LocalDate dateOfBirth, String address) {
        super(userId, firstName, lastName, userName, password, active);
        this.traineeId = traineeId;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
    }
}