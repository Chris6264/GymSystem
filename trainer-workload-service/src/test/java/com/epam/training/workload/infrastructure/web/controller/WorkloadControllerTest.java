package com.epam.training.workload.infrastructure.web.controller;

import com.epam.training.workload.application.exception.WorkloadNotFoundException;
import com.epam.training.workload.application.port.in.WorkloadUseCase;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import com.epam.training.workload.domain.model.ActionType;
import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.domain.model.WorkloadChange;
import com.epam.training.workload.infrastructure.web.dto.request.WorkloadUpdateRequest;
import com.epam.training.workload.infrastructure.web.mapper.WorkloadWebMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkloadControllerTest {

    @Mock
    private WorkloadUseCase workloadUseCase;

    @Mock
    private WorkloadWebMapper mapper;

    @InjectMocks
    private WorkloadController controller;

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    private WorkloadUpdateRequest request(ActionType action) {
        return new WorkloadUpdateRequest(
                trainer.username(), trainer.firstName(), trainer.lastName(),
                trainer.active(), date, 60L, action
        );
    }

    @Test
    void shouldDelegateWorkloadUpdateAndReturnOk() {
        var request = request(ActionType.ADD);
        var change = new WorkloadChange(trainer, date, 60L, ActionType.ADD);

        when(mapper.toDomain(request)).thenReturn(change);
        when(workloadUseCase.updateWorkload(change))
                .thenReturn(TrainerWorkload.empty(trainer).apply(change));

        var response = controller.updateWorkload(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNull(response.getBody());

        verify(mapper).toDomain(request);
        verify(workloadUseCase).updateWorkload(change);
    }

    @Test
    void shouldReturnMonthlyWorkload() {
        var period = YearMonth.of(2026, 12);

        when(workloadUseCase.getMonthlyDuration(trainer.username(), period))
                .thenReturn(180L);

        var response = controller.getMonthlyWorkload(
                trainer.username(), 2026, 12
        );

        assertEquals(HttpStatus.OK, response.getStatusCode());

        var body = response.getBody();

        assertNotNull(body);
        assertEquals(trainer.username(), body.trainerUsername());
        assertEquals(2026, body.year());
        assertEquals(12, body.month());
        assertEquals(180L, body.trainingSummaryDuration());

        verify(workloadUseCase).getMonthlyDuration(trainer.username(), period);
        verifyNoInteractions(mapper);
    }

    @Test
    void shouldPropagateWorkloadConflict() {
        var request = request(ActionType.DELETE);
        var change = new WorkloadChange(trainer, date, 60L, ActionType.DELETE);

        when(mapper.toDomain(request)).thenReturn(change);
        when(workloadUseCase.updateWorkload(change))
                .thenThrow(new WorkloadConflictException("Insufficient workload"));

        assertThrows(WorkloadConflictException.class,
                () -> controller.updateWorkload(request));
    }

    @Test
    void shouldPropagateWorkloadNotFound() {
        when(workloadUseCase.getMonthlyDuration(
                trainer.username(), YearMonth.of(2026, 12)))
                .thenThrow(new WorkloadNotFoundException("Workload not found"));

        assertThrows(WorkloadNotFoundException.class,
                () -> controller.getMonthlyWorkload(trainer.username(), 2026, 12));
    }
}