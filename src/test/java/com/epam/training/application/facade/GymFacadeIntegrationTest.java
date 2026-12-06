package com.epam.training.application.facade;
import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.TraineeProfileUpdate;
import com.epam.training.application.dto.TrainerProfileUpdate;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.dto.TraineeTrainingCriteria;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainerAssignmentRequest;
import com.epam.training.application.exception.AuthenticationException;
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
        assertNull(gym.selectTrainer(tr).orElseThrow().getPassword()); assertNull(gym.selectTrainee(te).orElseThrow().getPassword());
        gym.changeTrainerPassword(tr.username(),tr.password(),"NewTrainerPass12"); gym.changeTraineePassword(te.username(),te.password(),"NewTraineePass12");
        assertFalse(gym.authenticateTrainer(tr.username(),tr.password())); assertFalse(gym.authenticateTrainee(te.username(),te.password()));
        tr=new AuthenticationRequest(tr.username(),"NewTrainerPass12"); te=new AuthenticationRequest(te.username(),"NewTraineePass12");
        gym.deactivateTrainer(tr); gym.deactivateTrainee(te); assertFalse(gym.selectTrainer(tr).orElseThrow().isActive()); assertFalse(gym.selectTrainee(te).orElseThrow().isActive());
        var inactive=te; assertThrows(IllegalStateException.class,()->gym.deactivateTrainee(inactive));
        gym.activateTrainer(tr); gym.activateTrainee(te); assertTrue(gym.selectTrainer(tr).orElseThrow().isActive()); assertTrue(gym.selectTrainee(te).orElseThrow().isActive());
        var updatedTrainer=gym.updateTrainer(tr,new TrainerProfileUpdate("New","Trainer",2L));
        var updatedTrainee=gym.updateTrainee(te,new TraineeProfileUpdate("New","Trainee",LocalDate.of(2000,1,1),"New address"));
        assertEquals(trainer.profile().getUserId(),updatedTrainer.getUserId()); assertEquals(trainee.profile().getUserId(),updatedTrainee.getUserId());
        assertNull(updatedTrainer.getPassword()); assertNull(updatedTrainee.getPassword());
        assertTrue(gym.authenticateTrainer(updatedTrainer.getUserName(),tr.password())); assertTrue(gym.authenticateTrainee(updatedTrainee.getUserName(),te.password()));
        gym.deleteTrainee(new AuthenticationRequest(updatedTrainee.getUserName(),te.password())); assertFalse(gym.authenticateTrainee(updatedTrainee.getUserName(),te.password()));
    }
    @Test void trainingAndAssignmentLifecycleEnforcesOwnership() {
        var gym=facade(); var trainer=gym.createTrainer(TestDataFactory.createTrainer()); var trainee=gym.createTrainee(TestDataFactory.createTrainee()); var other=gym.createTrainee(TestDataFactory.createTrainee());
        var tr=new AuthenticationRequest(trainer.profile().getUserName(),trainer.initialPassword()); var te=new AuthenticationRequest(trainee.profile().getUserName(),trainee.initialPassword()); var unrelated=new AuthenticationRequest(other.profile().getUserName(),other.initialPassword());
        assertEquals(1,gym.getUnassignedTrainers(te).size());
        assertEquals(1,gym.updateTraineeTrainers(te,new TrainerAssignmentRequest(Set.of(tr.username()))).size()); assertTrue(gym.getUnassignedTrainers(te).isEmpty());
        var day=LocalDate.of(2026,12,1); var creation=new TrainingCreationRequest(te.username(),"Cardio",1L,day,Duration.ofHours(1));
        var training=gym.createTraining(tr,creation); assertNotNull(training.getTrainingId());
        assertEquals(1,gym.getTrainerTrainings(tr,new TrainerTrainingCriteria(day,day,null)).size()); assertEquals(1,gym.getTraineeTrainings(te,new TraineeTrainingCriteria(day,day,null,1L)).size());
        assertTrue(gym.selectTraining(tr,training.getTrainingId()).isPresent()); assertTrue(gym.selectTraining(te,training.getTrainingId()).isPresent()); assertTrue(gym.selectTraining(unrelated,training.getTrainingId()).isEmpty());
        assertTrue(gym.getTraineeTrainings(unrelated,new TraineeTrainingCriteria(null,null,null,null)).isEmpty());
        assertThrows(AuthenticationException.class,()->gym.createTraining(te,creation)); assertThrows(AuthenticationException.class,()->gym.getUnassignedTrainers(tr));
        gym.updateTraineeTrainers(te,new TrainerAssignmentRequest(Set.of())); assertTrue(gym.selectTraining(te,training.getTrainingId()).isPresent());
        gym.deleteTrainee(te); assertTrue(trainingDao.select(training.getTrainingId()).isEmpty()); assertTrue(trainerDao.select(trainer.profile().getTrainerId()).isPresent());
    }
}
