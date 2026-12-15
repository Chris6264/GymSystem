package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.*;
import com.epam.training.domain.model.*;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.infrastructure.web.dto.request.*;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.jupiter.api.Assertions.*;

class MapperEdgeCasesTest {
    @Test void trainingMappingsAcceptNullInputs() {
        TrainingWebMapper mapper = new TrainingWebMapperImpl();
        assertNull(mapper.toCriteria((TraineeTrainingFilterRequest) null));
        assertNull(mapper.toCriteria((TrainerTrainingFilterRequest) null));
        assertNull(mapper.toTraineeResponse(null));
        assertNull(mapper.toTrainerResponse(null));
    }
    @Test void profileMappingsHandleNullInputsAndAssociations() {
        try (var context = new AnnotationConfigApplicationContext("com.epam.training.infrastructure.web.mapper")) {
            var trainer = context.getBean(TrainerWebMapper.class);
            var trainee = context.getBean(TraineeWebMapper.class);
            assertNull(trainer.toProfileUpdate(null));
            assertNull(trainer.toSummaryResponse((Trainer) null));
            assertNull(trainer.toSummaryResponse((TraineeSummary) null));
            assertNull(trainee.toProfileUpdate(null));
            assertNull(trainee.toAssignmentRequest(null));
            assertNull(trainee.toSummaryResponse(null));
            assertNull(context.getBean(TrainingTypeWebMapper.class).toResponse(null));
            assertNull(trainer.toProfileResponse(new TrainerProfile("A.B", "A", "B", null, true, null)).trainees());
            assertNull(trainee.toProfileResponse(new TraineeProfile("C.D", "C", "D", null, null, true, null)).trainers());
            assertThrows(ValidationException.class, () -> trainee.toAssignmentRequest(new TrainerAssignmentUpdateRequest(null)));
            var registration = context.getBean(RegistrationWebMapper.class).toResponse(new ProfileCreationResult<Trainee>(null, "test-password"));
            assertNull(registration.username());
            assertEquals("test-password", registration.password());
        }
    }
}
