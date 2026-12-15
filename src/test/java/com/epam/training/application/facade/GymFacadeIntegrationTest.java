package com.epam.training.application.facade;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.UserDao;
import com.epam.training.support.AbstractJpaIntegrationTest;
import com.epam.training.support.fixture.TestDataFactory;
import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
class GymFacadeIntegrationTest extends AbstractJpaIntegrationTest {
    private GymFacade facade() { return context.getBean(GymFacade.class); }
    @Test void profileLifecycleAndPasswordChanges() {
        var gym=facade(); var trainer=gym.createTrainer(TestDataFactory.createTrainer()); var trainee=gym.createTrainee(TestDataFactory.createTrainee());
        var tr=new AuthenticationRequest(trainer.profile().getUserName(),trainer.initialPassword()); var te=new AuthenticationRequest(trainee.profile().getUserName(),trainee.initialPassword());
        assertNull(trainer.profile().getPassword()); assertNull(trainee.profile().getPassword());
        assertNotEquals(tr.password(),context.getBean(UserDao.class).selectByUsername(tr.username()).orElseThrow().password());
        assertTrue(gym.authenticateTrainer(tr.username(),tr.password())); assertTrue(gym.authenticateTrainee(te.username(),te.password()));
        assertFalse(gym.authenticateTrainee(tr.username(),tr.password())); assertFalse(gym.authenticateTrainer(te.username(),te.password()));
        assertEquals(tr.username(),gym.selectTrainer(tr,tr.username()).orElseThrow().username()); assertEquals(te.username(),gym.selectTrainee(te,te.username()).orElseThrow().username());
        gym.changeTrainerPassword(tr.username(),tr.password(),"NewTrainerPass12"); gym.changeTraineePassword(te.username(),te.password(),"NewTraineePass12");
        assertFalse(gym.authenticateTrainer(tr.username(),tr.password())); assertFalse(gym.authenticateTrainee(te.username(),te.password()));
        tr=new AuthenticationRequest(tr.username(),"NewTrainerPass12"); te=new AuthenticationRequest(te.username(),"NewTraineePass12");
        gym.deactivateTrainer(tr,tr.username()); gym.deactivateTrainee(te,te.username()); assertFalse(gym.selectTrainer(tr,tr.username()).orElseThrow().active()); assertFalse(gym.selectTrainee(te,te.username()).orElseThrow().active());
        var inactive=te; assertThrows(ConflictException.class,()->gym.deactivateTrainee(inactive,inactive.username()));
        gym.activateTrainer(tr,tr.username()); gym.activateTrainee(te,te.username()); assertTrue(gym.selectTrainer(tr,tr.username()).orElseThrow().active()); assertTrue(gym.selectTrainee(te,te.username()).orElseThrow().active());
        var updatedTrainer=gym.updateTrainer(tr,tr.username(),new TrainerProfileUpdate("New","Trainer",true));
        var updatedTrainee=gym.updateTrainee(te,te.username(),new TraineeProfileUpdate("New","Trainee",LocalDate.of(2000,1,1),"New address",true));
        assertEquals(tr.username(),updatedTrainer.username()); assertEquals(te.username(),updatedTrainee.username());
        assertEquals(1L,updatedTrainer.specialization().getTrainingTypeId()); assertEquals("New address",updatedTrainee.address());
        assertTrue(gym.authenticateTrainer(updatedTrainer.username(),tr.password())); assertTrue(gym.authenticateTrainee(updatedTrainee.username(),te.password()));
        gym.deleteTrainee(te,te.username()); assertFalse(gym.authenticateTrainee(updatedTrainee.username(),te.password()));
    }
    @Test void trainingAndAssignmentLifecycleEnforcesOwnership() {
        var gym=facade(); var trainer=gym.createTrainer(TestDataFactory.createTrainer()); var trainee=gym.createTrainee(TestDataFactory.createTrainee()); var other=gym.createTrainee(TestDataFactory.createTrainee());
        var tr=new AuthenticationRequest(trainer.profile().getUserName(),trainer.initialPassword()); var te=new AuthenticationRequest(trainee.profile().getUserName(),trainee.initialPassword()); var unrelated=new AuthenticationRequest(other.profile().getUserName(),other.initialPassword());
        assertEquals(1,gym.getUnassignedTrainers(te,te.username()).size());
        assertEquals(1,gym.updateTraineeTrainers(te,te.username(),new TrainerAssignmentRequest(Set.of(tr.username()))).size()); assertTrue(gym.getUnassignedTrainers(te,te.username()).isEmpty());
        var day=LocalDate.of(2026,12,1); var creation=new TrainingCreationRequest(te.username(),tr.username(),"Cardio",day,Duration.ofHours(1));
        var training=gym.createTraining(tr,creation); assertNotNull(training.getTrainingId());
        assertEquals(1,gym.getTrainerTrainings(tr,tr.username(),new TrainerTrainingCriteria(day,day,null)).size()); assertEquals(1,gym.getTraineeTrainings(te,te.username(),new TraineeTrainingCriteria(day,day,null,1L)).size());
        assertTrue(gym.selectTraining(tr,training.getTrainingId()).isPresent()); assertTrue(gym.selectTraining(te,training.getTrainingId()).isPresent()); assertTrue(gym.selectTraining(unrelated,training.getTrainingId()).isEmpty());
        assertTrue(gym.getTraineeTrainings(unrelated,unrelated.username(),new TraineeTrainingCriteria(null,null,null,null)).isEmpty());
        assertThrows(AuthorizationException.class,()->gym.createTraining(te,creation)); assertThrows(AuthorizationException.class,()->gym.getUnassignedTrainers(tr,tr.username()));
        gym.updateTraineeTrainers(te,te.username(),new TrainerAssignmentRequest(Set.of())); assertTrue(gym.selectTraining(te,training.getTrainingId()).isPresent());
        gym.deleteTrainee(te,te.username()); assertTrue(trainingDao.select(training.getTrainingId()).isEmpty()); assertTrue(trainerDao.select(trainer.profile().getTrainerId()).isPresent());
    }
}
