package com.epam.training.infrastructure.persistence.dao.jpa;
import com.epam.training.application.port.out.TrainingTypeDao;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.support.AbstractJpaIntegrationTest;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class JpaTrainingTypeDaoIntegrationTest extends AbstractJpaIntegrationTest {
    @Test void catalogContainsSeededTypesInIdOrder() {
        var types=context.getBean(TrainingTypeDao.class).findAll();
        assertEquals(List.of(1L,2L,3L),types.stream().map(TrainingType::getTrainingTypeId).toList());
        assertEquals(List.of("Cardio","Strength","Yoga"),types.stream().map(TrainingType::getTrainingTypeName).toList());
    }
}
