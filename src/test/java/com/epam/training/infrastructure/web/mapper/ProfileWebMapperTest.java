package com.epam.training.infrastructure.web.mapper;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TraineeProfile;
import com.epam.training.application.dto.TrainerSummary;
import com.epam.training.application.dto.TraineeSummary;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerAssignmentUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerReferenceRequest;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ProfileWebMapperTest {
    private AnnotationConfigApplicationContext context;
    private TrainerWebMapper trainerMapper;
    private TraineeWebMapper traineeMapper;
    private TrainingTypeWebMapper typeMapper;
    private RegistrationWebMapper registrationMapper;
    @BeforeAll void initializeMappers() {
        context=new AnnotationConfigApplicationContext("com.epam.training.infrastructure.web.mapper");
        trainerMapper=context.getBean(TrainerWebMapper.class); traineeMapper=context.getBean(TraineeWebMapper.class);
        typeMapper=context.getBean(TrainingTypeWebMapper.class); registrationMapper=context.getBean(RegistrationWebMapper.class);
    }
    @AfterAll void closeMappers() { if(context!=null) context.close(); }
    @Test void registrationIgnoresGeneratedFieldsAndDefaultsToActive() {
        var trainer=trainerMapper.toDomain(new TrainerRegistrationRequest("Daniel","Smith",1L));
        assertNull(trainer.getUserId()); assertNull(trainer.getTrainerId()); assertNull(trainer.getUserName()); assertNull(trainer.getPassword()); assertTrue(trainer.isActive());
        assertEquals(1L,trainer.getSpecialization().getTrainingTypeId());
        var trainee=traineeMapper.toDomain(new TraineeRegistrationRequest("Emily","Smith",LocalDate.of(2000,5,15),"Test address"));
        assertNull(trainee.getUserId()); assertNull(trainee.getTraineeId()); assertNull(trainee.getUserName()); assertNull(trainee.getPassword()); assertTrue(trainee.isActive());
        assertEquals(LocalDate.of(2000,5,15),trainee.getDateOfBirth()); assertEquals("Test address",trainee.getAddress());
    }
    @Test void updatesMapIsActiveAndOptionalFields() {
        var trainer=trainerMapper.toProfileUpdate(new TrainerUpdateRequest("Daniel","Changed",false)); assertFalse(trainer.active()); assertEquals("Changed",trainer.lastName());
        var trainee=traineeMapper.toProfileUpdate(new TraineeUpdateRequest("Emily","Changed",null,null,true)); assertTrue(trainee.active()); assertNull(trainee.dateOfBirth()); assertNull(trainee.address());
    }
    @Test void assignmentMappingDeduplicatesAndHandlesEmptyList() {
        var ref=new TrainerReferenceRequest("Daniel.Smith"); var result=traineeMapper.toAssignmentRequest(new TrainerAssignmentUpdateRequest(List.of(ref,ref)));
        assertEquals(Set.of("Daniel.Smith"),result.trainerUsernames()); assertTrue(traineeMapper.toAssignmentRequest(new TrainerAssignmentUpdateRequest(List.of())).trainerUsernames().isEmpty());
    }
    @Test void responseMappersPreserveNestedSummariesAndUseExpectedNames() {
        var trainee=new TraineeProfile("Emily.Smith","Emily","Smith",null,null,true,List.of(new TrainerSummary("Daniel.Smith","Daniel","Smith",TestData.type())));
        var trainer=new TrainerProfile("Daniel.Smith","Daniel","Smith",TestData.type(),false,List.of(new TraineeSummary("Emily.Smith","Emily","Smith")));
        var a=traineeMapper.toProfileResponse(trainee); assertTrue(a.isActive()); assertEquals("Daniel.Smith",a.trainers().get(0).username()); assertEquals("Cardio",a.trainers().get(0).specialization().trainingTypeName());
        assertEquals("Emily.Smith",traineeMapper.toUpdateResponse(trainee).username());
        var b=trainerMapper.toProfileResponse(trainer); assertFalse(b.isActive()); assertEquals("Emily.Smith",b.trainees().get(0).username()); assertEquals("Cardio",b.specialization().trainingTypeName());
        assertEquals("Daniel.Smith",trainerMapper.toUpdateResponse(trainer).username());
        assertEquals("Jane.Smith",trainerMapper.toSummaryResponseList(List.of(TestData.trainer())).get(0).username());
    }
    @Test void registrationResponseIncludesOnlyGeneratedCredentials() {
        var response=registrationMapper.toResponse(new ProfileCreationResult<>(TestData.trainer(),"InitialPass123"));
        assertEquals("Jane.Smith",response.username()); assertEquals("InitialPass123",response.password());
        assertEquals("Cardio",typeMapper.toResponseList(List.of(TestData.type())).get(0).trainingTypeName());
    }
    @Test void nullAndEmptyBranches() {
        assertNull(trainerMapper.toDomain(null)); assertNull(traineeMapper.toDomain(null));
        assertNull(trainerMapper.toProfileResponse(null)); assertNull(traineeMapper.toProfileResponse(null));
        assertNull(trainerMapper.toUpdateResponse(null)); assertNull(traineeMapper.toUpdateResponse(null));
        assertNull(trainerMapper.toSummaryResponseList(null)); assertTrue(trainerMapper.toSummaryResponseList(List.of()).isEmpty());
        assertNull(typeMapper.toResponseList(null)); assertTrue(typeMapper.toResponseList(List.of()).isEmpty());
        assertNull(registrationMapper.toResponse(null));
    }
}
