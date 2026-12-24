package com.epam.training.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.NoArgsConstructor;
import lombok.AccessLevel;
import org.hibernate.annotations.DynamicUpdate;

@Getter @Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString
@DynamicUpdate
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    @Setter(AccessLevel.NONE)
    private Long userId;

    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @Column(name = "last_name", length = 100, nullable = false)
    private String lastName;

    @Column(name = "user_name", length = 100, nullable = false, unique = true, updatable = false)
    @Setter(AccessLevel.NONE)
    private String userName;

    @ToString.Exclude
    @Column(name = "password", length = 255, nullable = false)
    private String password;

    @Setter(AccessLevel.NONE)
    @Column(name = "active", nullable = false)
    private boolean active;

    @Setter(AccessLevel.NONE)
    @Column(name = "token_version", nullable = false, columnDefinition = "bigint default 0")
    private long tokenVersion = 0L;

    public UserEntity(String firstName, String lastName, String userName, String password, boolean active) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.userName = userName;
        this.password = password;
        this.active = active;
    }

    public void setActive(boolean active) {
        if (this.active == active) return;

        this.active = active;
        this.tokenVersion++;
    }
}