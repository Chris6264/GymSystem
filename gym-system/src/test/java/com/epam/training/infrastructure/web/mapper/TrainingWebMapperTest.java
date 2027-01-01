package com.epam.training.infrastructure.web.mapper;
import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.infrastructure.web.dto.request.AddTrainingRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeTrainingFilterRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerTrainingFilterRequest;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class TrainingWebMapperTest {
    private final TrainingWebMapper mapper=Mappers.getMapper(TrainingWebMapper.class);
    private final LocalDate day=LocalDate.of(2026,12,14);
    @Test void creationConvertsMinutesToDuration() {
        var request=new AddTrainingRequest("Emily.Smith","Daniel.Smith","Cardio",day,90L); var dto=mapper.toCreationRequest(request);
        assertEquals(request.traineeUsername(),dto.traineeUsername()); assertEquals(request.trainerUsername(),dto.trainerUsername()); assertEquals("Cardio",dto.trainingName()); assertEquals(day,dto.trainingDate()); assertEquals(Duration.ofMinutes(90),dto.trainingDuration());
    }
    @Test void filterMappingsPreserveOptionalFields() {
        var trainee=mapper.toCriteria(new TraineeTrainingFilterRequest(day,null,"Daniel",1L)); assertEquals(day,trainee.fromDate()); assertNull(trainee.toDate()); assertEquals("Daniel",trainee.trainerName()); assertEquals(1L,trainee.trainingTypeId());
        var trainer=mapper.toCriteria(new TrainerTrainingFilterRequest(null,day,"Emily")); assertNull(trainer.fromDate()); assertEquals(day,trainer.toDate()); assertEquals("Emily",trainer.traineeName());
    }
    @Test void responseProjectionConvertsDurationAndUsesCorrectParticipantName() {
        var summary=new TrainingSummary("Cardio",day,"Cardio",Duration.ofMinutes(60),"Daniel Smith","Emily Smith");
        var trainee=mapper.toTraineeResponseList(List.of(summary)).get(0); var trainer=mapper.toTrainerResponseList(List.of(summary)).get(0);
        assertEquals(60L,trainee.trainingDuration()); assertEquals("Daniel Smith",trainee.trainerName()); assertEquals(60L,trainer.trainingDuration()); assertEquals("Emily Smith",trainer.traineeName());
        assertEquals(day,trainee.trainingDate()); assertEquals("Cardio",trainer.trainingType());
    }
    @Test void durationHelpersPreserveNullAndUseWholeMinutes() { assertNull(mapper.toDuration(null)); assertNull(mapper.toMinutes(null)); assertEquals(Duration.ofMinutes(1),mapper.toDuration(1L)); assertEquals(1L,mapper.toMinutes(Duration.ofSeconds(119))); }
    @Test void nullAndEmptyMappingBranches() { assertNull(mapper.toCreationRequest(null)); assertTrue(mapper.toTraineeResponseList(List.of()).isEmpty()); assertTrue(mapper.toTrainerResponseList(List.of()).isEmpty()); assertNull(mapper.toTraineeResponseList(null)); assertNull(mapper.toTrainerResponseList(null)); }
}
