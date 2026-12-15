package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.mapper.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MissingProfileControllerTest {
    @Mock GymFacade facade;
    @Mock TrainerWebMapper trainerMapper;
    @Mock TraineeWebMapper traineeMapper;
    @Mock RegistrationWebMapper registrationMapper;
    @Mock TrainingWebMapper trainingMapper;
    @InjectMocks TrainerController trainerController;
    @InjectMocks TraineeController traineeController;
    private final AuthenticationRequest request = new AuthenticationRequest("Jane.Smith", "test-password");
    @Test void missingTrainerReturnsResourceError() {
        when(facade.selectTrainer(request, request.username())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> trainerController.getProfile(request, request.username()));
    }
    @Test void missingTraineeReturnsResourceError() {
        when(facade.selectTrainee(request, request.username())).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> traineeController.getProfile(request, request.username()));
    }
}
