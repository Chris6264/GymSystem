package com.epam.training.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.Immutable;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@ToString
@Entity
@Immutable
@Table(name = "training_types")
public class TrainingTypeEntity {
    @Id
    @Column(name = "training_type_id")
    private Long trainingTypeId;

    @Column(name = "training_type_name", length = 100, nullable = false, unique = true)
    private String trainingTypeName;

    public TrainingTypeEntity(String trainingTypeName) {
        this.trainingTypeName = trainingTypeName;
    }
}