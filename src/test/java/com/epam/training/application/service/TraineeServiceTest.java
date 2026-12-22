package com.epam.training.application.service;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.AuthenticationException;
import com.epam.training.application.exception.AuthorizationException;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.exception.ConflictException;
import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.RegistrationMetrics;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.application.security.AuthenticationGuard;
import com.epam.training.application.security.UserStatusService;
import com.epam.training.domain.exception.ValidationException;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceTest {
    @Mock TraineeDao dao;
    @Mock TrainerDao trainerDao;
    @Mock UserCredentialsService credentials;
    @Mock AuthenticationGuard authenticationGuard;
    @Mock UserStatusService userStatusService;
    @Mock RegistrationMetrics registrationMetrics;
    @InjectMocks TraineeService service;
    private final String username = "John.Smith";
    private final AuthenticationRequest request = new AuthenticationRequest(username, "TestPass123");
    private Trainee entity;

    @BeforeEach void setUp() { entity = TestData.trainee(); }
    private Trainee newEntity() { var value=TestData.trainee(); value.setUserId(null); value.setTraineeId(null); return value; }
    private TraineeProfileUpdate update() { return new TraineeProfileUpdate("Changed", "Name", LocalDate.of(2001, 1, 1), "New address", false); }
    @Test void createGeneratesCredentialsAndReturnsRedactedProfile() {
        var input=newEntity(); when(credentials.generateCredentials(input)).thenReturn("TestPass123");
        when(dao.create(input)).thenReturn(entity);
        ProfileCreationResult<Trainee> result=service.create(input);
        assertSame(entity,result.profile()); assertEquals("TestPass123",result.initialPassword()); assertNull(result.profile().getPassword());
        var order=inOrder(credentials,dao,registrationMetrics); order.verify(credentials).generateCredentials(input); order.verify(dao).create(input); order.verify(registrationMetrics).recordTraineeRegistration();
        verifyNoMoreInteractions(registrationMetrics);
        verifyNoInteractions(authenticationGuard,userStatusService);
    }
    @Test void createRejectsInvalidName() { var input=newEntity(); input.setFirstName(" "); assertThrows(ValidationException.class,()->service.create(input)); verifyNoInteractions(dao,credentials,registrationMetrics); }
    @Test void createRejectsGeneratedProfileId() { var input=newEntity(); input.setTraineeId(9L); assertThrows(ValidationException.class,()->service.create(input)); verifyNoInteractions(dao,credentials,registrationMetrics); }
    @Test void createRejectsGeneratedUserId() { var input=newEntity(); input.setUserId(9L); assertThrows(ValidationException.class,()->service.create(input)); verifyNoInteractions(dao,credentials,registrationMetrics); }
    @Test void createRejectsNull() { assertThrows(ValidationException.class,()->service.create(null)); verifyNoInteractions(dao,credentials,registrationMetrics); }
    @Test void createPropagatesPersistenceFailure() { var input=newEntity(); when(dao.create(input)).thenThrow(new IllegalStateException("DB failure")); assertThrows(IllegalStateException.class,()->service.create(input)); verifyNoInteractions(registrationMetrics); }
    @Test void createPropagatesCredentialGenerationFailure() { var input=newEntity(); when(credentials.generateCredentials(input)).thenThrow(new IllegalStateException("Credential generation failed")); assertThrows(IllegalStateException.class,()->service.create(input)); verifyNoInteractions(dao,registrationMetrics); }
    @Test
    void selectMapsProfileAndAssignedUsers() {
        Trainer trainer = TestData.trainer();

        TrainerSummary summary = new TrainerSummary(
                trainer.getUserName(),
                trainer.getFirstName(),
                trainer.getLastName(),
                trainer.getSpecialization()
        );

        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));
        when(trainerDao.findAssignedByTraineeUsername(username)).thenReturn(List.of(summary));

        var profile = service.select(request, username).orElseThrow();

        assertEquals(username, profile.username());
        assertEquals(entity.getFirstName(), profile.firstName());
        assertEquals(entity.getLastName(), profile.lastName());
        assertEquals(entity.isActive(), profile.active());
        assertEquals(1, profile.trainers().size());
        assertEquals(summary.username(), profile.trainers().get(0).username());
        assertEquals(summary.firstName(), profile.trainers().get(0).firstName());
        assertEquals(summary.lastName(), profile.trainers().get(0).lastName());
        assertEquals(summary.specialization(), profile.trainers().get(0).specialization());

        verify(authenticationGuard).requireTrainee(request, username);
    }    @Test void selectMissingReturnsEmpty() { when(dao.selectByUsername(username)).thenReturn(Optional.empty()); assertTrue(service.select(request,username).isEmpty()); verifyNoInteractions(trainerDao); }
    @Test void selectRejectsUnauthorizedOwnerBeforeDao() {
        doThrow(new AuthorizationException("Forbidden")).when(authenticationGuard).requireTrainee(request,"Other.User");
        assertThrows(AuthorizationException.class,()->service.select(request,"Other.User")); verifyNoInteractions(dao,trainerDao);
    }
    @Test void updatePreservesIdentityAndPasswordAndMapsChangedFields() {
        when(dao.selectByUsername(username)).thenReturn(Optional.of(entity));
        String originalPassword=entity.getPassword();
        when(dao.update(any(Trainee.class))).thenAnswer(i->{ Trainee saved=i.getArgument(0); assertEquals(originalPassword,saved.getPassword()); return saved; });
        var profile=service.update(request,username,update());
        var captor=ArgumentCaptor.forClass(Trainee.class); verify(dao).update(captor.capture()); var saved=captor.getValue();
        assertEquals(entity.getUserId(),saved.getUserId()); assertEquals(entity.getTraineeId(),saved.getTraineeId());
        assertEquals(username,saved.getUserName());
        assertEquals("Changed",saved.getFirstName()); assertEquals("Name",saved.getLastName()); assertFalse(saved.isActive());
        assertEquals(username,profile.username()); assertFalse(profile.active()); verifyNoInteractions(credentials);
        assertEquals(LocalDate.of(2001,1,1),saved.getDateOfBirth()); assertEquals("New address",saved.getAddress());
    }
    @Test void updateRejectsMissingProfile() { when(dao.selectByUsername(username)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->service.update(request,username,update())); verify(dao,never()).update(any()); }
    @Test void updateRejectsNullBody() { assertThrows(ValidationException.class,()->service.update(request,username,null)); verify(dao,never()).update(any()); }
    @Test void updateRejectsNullActive() { assertThrows(ValidationException.class,()->service.update(request,username,new TraineeProfileUpdate("Changed", "Name", null, null, null))); verify(dao,never()).update(any()); }
    @Test void updateRejectsInvalidName() { when(dao.selectByUsername(username)).thenReturn(Optional.of(entity)); assertThrows(ValidationException.class,()->service.update(request,username,new TraineeProfileUpdate(" ", "Name", null, null, true))); verify(dao,never()).update(any()); }
    @Test void updateRejectsInvalidCredentialsBeforePersistence() { doThrow(new AuthenticationException("Invalid credentials")).when(authenticationGuard).requireTrainee(request,username); assertThrows(AuthenticationException.class,()->service.update(request,username,update())); verifyNoInteractions(dao,credentials); }
    @Test void updatePropagatesPersistenceFailure() { when(dao.selectByUsername(username)).thenReturn(Optional.of(entity)); when(dao.update(any(Trainee.class))).thenThrow(new IllegalStateException("DB failure")); assertThrows(IllegalStateException.class,()->service.update(request,username,update())); }
    @Test void activationDelegatesToStatusService() { service.activate(request, username); verify(authenticationGuard).requireTraineeForReactivation(request, username);verify(userStatusService).changeStatus(username, true);}
    @Test void statusConflictPropagates() { doThrow(new ConflictException("Already active")).when(userStatusService).changeStatus(username,true); assertThrows(ConflictException.class,()->service.activate(request,username)); }
    @Test void statusChangeRequiresOwnership() { doThrow(new AuthorizationException("Forbidden")).when(authenticationGuard).requireTrainee(request,"Other.User"); assertThrows(AuthorizationException.class,()->service.deactivate(request,"Other.User")); verifyNoInteractions(userStatusService); }
    @Test void deleteDelegatesToDaoAfterOwnershipCheck() { when(dao.selectByUsername(username)).thenReturn(Optional.of(entity)); service.delete(request,username); var order=inOrder(authenticationGuard,dao); order.verify(authenticationGuard).requireTrainee(request,username); order.verify(dao).selectByUsername(username); order.verify(dao).delete(entity.getTraineeId()); }
    @Test void deleteRejectsMissingProfile() { when(dao.selectByUsername(username)).thenReturn(Optional.empty()); assertThrows(ResourceNotFoundException.class,()->service.delete(request,username)); verify(dao,never()).delete(anyLong()); }
    @Test void deleteRejectsWrongOwner() { doThrow(new AuthorizationException("Forbidden")).when(authenticationGuard).requireTrainee(request,"Other.User"); assertThrows(AuthorizationException.class,()->service.delete(request,"Other.User")); verifyNoInteractions(dao); }
    @Test void availableTrainersAreRedacted() { Trainer trainer=TestData.trainer(); when(trainerDao.findActiveUnassignedByTraineeUsername(username)).thenReturn(List.of(trainer)); assertEquals(List.of(trainer),service.getUnassignedTrainers(request,username)); assertNull(trainer.getPassword()); verify(authenticationGuard).requireTrainee(request,username); }
    @Test void availableTrainersCanBeEmpty() { when(trainerDao.findActiveUnassignedByTraineeUsername(username)).thenReturn(List.of()); assertTrue(service.getUnassignedTrainers(request,username).isEmpty()); }
    @Test void assignmentReplacesAndRedacts() { Trainer trainer=TestData.trainer(); var assignment=new TrainerAssignmentRequest(Set.of(trainer.getUserName())); when(dao.updateTrainers(username,assignment.trainerUsernames())).thenReturn(List.of(trainer)); assertEquals(List.of(trainer),service.updateTrainers(request,username,assignment)); assertNull(trainer.getPassword()); verify(authenticationGuard).requireTrainee(request,username); }
    @Test void assignmentAcceptsEmptySet() { when(dao.updateTrainers(username,Set.of())).thenReturn(List.of()); assertTrue(service.updateTrainers(request,username,new TrainerAssignmentRequest(Set.of())).isEmpty()); verify(dao).updateTrainers(username,Set.of()); }
    @Test void assignmentRejectsBlankUsername() { assertThrows(ValidationException.class,()->service.updateTrainers(request,username,new TrainerAssignmentRequest(Set.of(" ")))); verifyNoInteractions(dao); }
    @Test void assignmentRejectsNullElement() { var names=new HashSet<String>(); names.add(null); assertThrows(ValidationException.class,()->service.updateTrainers(request,username,new TrainerAssignmentRequest(names))); verifyNoInteractions(dao); }
    @Test void assignmentRejectsNullRequest() { assertThrows(ValidationException.class,()->service.updateTrainers(request,username,null)); verifyNoInteractions(dao); }
    @Test void assignmentRejectsWrongOwner() { doThrow(new AuthorizationException("Forbidden")).when(authenticationGuard).requireTrainee(request,"Other.User"); assertThrows(AuthorizationException.class,()->service.updateTrainers(request,"Other.User",new TrainerAssignmentRequest(Set.of()))); verifyNoInteractions(dao); }
    @Test void assignmentPropagatesMissingTrainer() { var names=Set.of("Missing.Trainer"); when(dao.updateTrainers(username,names)).thenThrow(new ResourceNotFoundException("Trainer not found")); assertThrows(ResourceNotFoundException.class,()->service.updateTrainers(request,username,new TrainerAssignmentRequest(names))); }
}
