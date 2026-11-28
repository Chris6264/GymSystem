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

    private LocalDate dateOfBirth;
    private String address;
    private Long userId;

    public Trainee(String firstName, String lastName, String userName, String password, boolean isActive,
                   LocalDate dateOfBirth, String address, Long userId)
    {
        super(firstName, lastName, userName, password, isActive);
        this.dateOfBirth = dateOfBirth;
        this.address = address;
        this.userId = userId;
    }
}