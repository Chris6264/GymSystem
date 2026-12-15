package com.epam.training.infrastructure.persistence.entity;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EntityAssociationEdgeCasesTest {
    @Test void duplicateAddAndRepeatedRemoveKeepBothSidesConsistent() {
        var trainee = new TraineeEntity();
        var trainer = new TrainerEntity();
        trainee.addTrainer(trainer);
        trainee.addTrainer(trainer);
        assertEquals(1, trainee.getTrainers().size());
        assertEquals(1, trainer.getTrainees().size());
        trainee.removeTrainer(trainer);
        trainee.removeTrainer(trainer);
        assertTrue(trainee.getTrainers().isEmpty());
        assertTrue(trainer.getTrainees().isEmpty());
    }
    @Test void trainingTypeConstructorSetsNameWithoutInventingId() {
        var type = new TrainingTypeEntity("Cardio");
        assertEquals("Cardio", type.getTrainingTypeName());
        assertNull(type.getTrainingTypeId());
    }
}
