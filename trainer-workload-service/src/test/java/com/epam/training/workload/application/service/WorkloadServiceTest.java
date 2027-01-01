package com.epam.training.workload.application.service;

import com.epam.training.workload.application.exception.WorkloadNotFoundException;
import com.epam.training.workload.application.port.out.WorkloadDao;
import com.epam.training.workload.domain.exception.ValidationException;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import com.epam.training.workload.domain.model.ActionType;
import com.epam.training.workload.domain.model.TrainerDetails;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.domain.model.WorkloadChange;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;

@ExtendWith(MockitoExtension.class)
class WorkloadServiceTest {

    @Mock
    private WorkloadDao workloadDao;

    @InjectMocks
    private WorkloadService service;

    private final TrainerDetails trainer =
            new TrainerDetails("Jane.Smith", "Jane", "Smith", true);

    private final LocalDate date = LocalDate.of(2026, 12, 15);

    private final YearMonth period = YearMonth.of(2026, 12);

    private WorkloadChange change(ActionType action) {
        return new WorkloadChange(trainer, date, 60, action);
    }

    private TrainerWorkload existingWorkload(long duration) {
        return new TrainerWorkload(trainer, Map.of(period, duration));
    }

    private void mockCurrentWorkload(Optional<TrainerWorkload> current) {
        when(workloadDao.updateAtomically(eq(trainer.username()), any()))
                .thenAnswer(invocation -> {
                    Function<Optional<TrainerWorkload>, TrainerWorkload> updater =
                            invocation.getArgument(1);

                    return updater.apply(current);
                });
    }

    @Test
    void shouldCreateWorkloadForNewTrainer() {
        mockCurrentWorkload(Optional.empty());

        var result = service.updateWorkload(change(ActionType.ADD));

        assertEquals(trainer, result.trainer());
        assertEquals(60L, result.monthlyDuration(period));

        verify(workloadDao).updateAtomically(eq(trainer.username()), any());
    }

    @Test
    void shouldAccumulateExistingWorkload() {
        mockCurrentWorkload(Optional.of(existingWorkload(120)));

        var result = service.updateWorkload(change(ActionType.ADD));

        assertEquals(180L, result.monthlyDuration(period));
    }

    @Test
    void shouldSubtractTrainingDuration() {
        mockCurrentWorkload(Optional.of(existingWorkload(120)));

        var result = service.updateWorkload(change(ActionType.DELETE));

        assertEquals(60L, result.monthlyDuration(period));
    }

    @Test
    void shouldRejectDeletionForUnknownTrainer() {
        mockCurrentWorkload(Optional.empty());

        assertThrows(WorkloadConflictException.class,
                () -> service.updateWorkload(change(ActionType.DELETE)));
    }

    @Test
    void shouldRejectDeletionExceedingCurrentDuration() {
        mockCurrentWorkload(Optional.of(existingWorkload(30)));

        assertThrows(WorkloadConflictException.class,
                () -> service.updateWorkload(change(ActionType.DELETE)));
    }

    @Test
    void shouldRejectNullWorkloadChange() {
        assertThrows(ValidationException.class,
                () -> service.updateWorkload(null));

        verifyNoInteractions(workloadDao);
    }

    @Test
    void shouldRetrieveMonthlyDuration() {
        when(workloadDao.selectByUsername(trainer.username()))
                .thenReturn(Optional.of(existingWorkload(180)));

        assertEquals(180L,
                service.getMonthlyDuration(trainer.username(), period));

        verify(workloadDao).selectByUsername(trainer.username());
    }

    @Test
    void shouldReturnZeroForMonthWithoutTrainings() {
        when(workloadDao.selectByUsername(trainer.username()))
                .thenReturn(Optional.of(existingWorkload(180)));

        assertEquals(0L,
                service.getMonthlyDuration(
                        trainer.username(), YearMonth.of(2026, 11)));
    }

    @Test
    void shouldRejectUnknownTrainerWorkload() {
        when(workloadDao.selectByUsername(trainer.username()))
                .thenReturn(Optional.empty());

        assertThrows(WorkloadNotFoundException.class,
                () -> service.getMonthlyDuration(trainer.username(), period));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void shouldRejectInvalidUsername(String username) {
        assertThrows(ValidationException.class,
                () -> service.getMonthlyDuration(username, period));

        verifyNoInteractions(workloadDao);
    }

    @Test
    void shouldRejectNullPeriod() {
        assertThrows(ValidationException.class,
                () -> service.getMonthlyDuration(trainer.username(), null));

        verifyNoInteractions(workloadDao);
    }

    @Test
    void shouldPropagatePersistenceFailure() {
        when(workloadDao.updateAtomically(eq(trainer.username()), any()))
                .thenThrow(new IllegalStateException("Persistence failure"));

        assertThrows(IllegalStateException.class,
                () -> service.updateWorkload(change(ActionType.ADD)));
    }

    @Test
    void shouldLogWorkloadUpdateWithoutExposingTrainerDetails() {
        Logger logger = (Logger) LoggerFactory.getLogger(WorkloadService.class);
        Level previousLevel = logger.getLevel();

        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();

        logger.addAppender(appender);
        logger.setLevel(Level.DEBUG);

        try {
            mockCurrentWorkload(Optional.empty());

            service.updateWorkload(change(ActionType.ADD));

            var messages = appender.list.stream()
                    .map(ILoggingEvent::getFormattedMessage)
                    .toList();

            assertTrue(messages.stream()
                    .anyMatch(message -> message.contains("Workload updated")));

            assertTrue(messages.stream()
                    .anyMatch(message -> message.contains("ADD")));

            assertFalse(messages.stream()
                    .anyMatch(message -> message.contains(trainer.username())));

            assertFalse(messages.stream()
                    .anyMatch(message -> message.contains(trainer.firstName())));

            assertFalse(messages.stream()
                    .anyMatch(message -> message.contains(trainer.lastName())));
        } finally {
            logger.detachAppender(appender);
            logger.setLevel(previousLevel);
            appender.stop();
        }
    }
}