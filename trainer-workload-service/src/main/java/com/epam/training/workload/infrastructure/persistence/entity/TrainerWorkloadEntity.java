package com.epam.training.workload.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.util.HashMap;
import java.util.Map;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "trainer_workloads")
public class TrainerWorkloadEntity {

    @Id
    @Column(name = "username", length = 100, nullable = false, updatable = false)
    private String username;

    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @Column(name = "last_name", length = 100, nullable = false)
    private String lastName;

    @Column(name = "active", nullable = false)
    private boolean active;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "monthly_workloads", joinColumns = @JoinColumn(name = "trainer_username"))
    @MapKeyColumn(name = "workload_period", length = 16)
    @Column(name = "duration_minutes", nullable = false)
    private Map<String, Long> monthlyDurations = new HashMap<>();

    public TrainerWorkloadEntity(String username, String firstName, String lastName, boolean active) {
        this.username = username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.active = active;
    }

    public void update(String firstName, String lastName, boolean active, Map<String, Long> monthlyDurations) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.active = active;

        this.monthlyDurations.clear();
        this.monthlyDurations.putAll(monthlyDurations);
    }
}