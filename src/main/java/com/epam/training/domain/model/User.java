package com.epam.training.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;

@Getter @Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@ToString
public abstract class User {
    private Long userId;
    private String firstName;
    private String lastName;
    private String userName;
    @ToString.Exclude
    private String password;
    private boolean active;
}