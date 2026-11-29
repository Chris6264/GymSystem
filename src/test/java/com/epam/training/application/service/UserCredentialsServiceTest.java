package com.epam.training.application.service;

import com.epam.training.application.port.out.TraineeDao;
import com.epam.training.application.port.out.TrainerDao;
import com.epam.training.domain.model.Trainee;
import com.epam.training.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCredentialsServiceTest {
    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TraineeDao traineeDao;

    @InjectMocks
    private UserCredentialsService service;

    @Test
    void generateWithoutCollision() {
        Trainee user = TestData.trainee();
        service.generateCredentials(user);
        assertEquals("John.Smith", user.getUserName());
        assertNotNull(user.getPassword());
        assertEquals(10, user.getPassword().length());
    }

    @Test
    void generateWithCollisionsAcrossDaos() {
        Trainee user = TestData.trainee();
        when(trainerDao.existsByUsername("John.Smith")).thenReturn(true);
        when(traineeDao.existsByUsername("John.Smith1")).thenReturn(true);
        service.generateCredentials(user);
        assertEquals("John.Smith2", user.getUserName());
        verify(trainerDao).existsByUsername("John.Smith2");
        verify(traineeDao).existsByUsername("John.Smith2");
    }

    @Test
    void preserveCredentialsWhenNameUnchanged() {
        Trainee existing = TestData.trainee();
        Trainee updated = TestData.trainee();
        updated.setUserName(null);
        updated.setPassword(null);
        service.updateCredentials(existing, updated);
        assertEquals(existing.getUserName(), updated.getUserName());
        assertEquals(existing.getPassword(), updated.getPassword());
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void regenerateWhenFirstNameChanges() {
        Trainee existing = TestData.trainee();
        Trainee updated = TestData.trainee();
        updated.setFirstName("Alex");
        service.updateCredentials(existing, updated);
        assertEquals("Alex.Smith", updated.getUserName());
        assertEquals(existing.getPassword(), updated.getPassword());
    }

    @Test
    void regenerateWhenLastNameChanges() {
        Trainee existing = TestData.trainee();
        Trainee updated = TestData.trainee();
        updated.setLastName("Mendez");
        when(trainerDao.existsByUsername("John.Mendez")).thenReturn(true);
        service.updateCredentials(existing, updated);
        assertEquals("John.Mendez1", updated.getUserName());
        assertEquals(existing.getPassword(), updated.getPassword());
    }
}
