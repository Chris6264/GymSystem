package com.epam.training.workload.infrastructure.web.mapper;

import com.epam.training.workload.domain.model.ActionType;
import com.epam.training.workload.infrastructure.web.dto.request.WorkloadUpdateRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.*;

class WorkloadWebMapperTest {

    private final WorkloadWebMapper mapper =
            Mappers.getMapper(WorkloadWebMapper.class);

    private static final LocalDate DATE = LocalDate.of(2026, 12, 15);

    private WorkloadUpdateRequest request(ActionType action, boolean active) {
        return new WorkloadUpdateRequest(
                "Jane.Smith", "Jane", "Smith",
                active, DATE, 60L, action
        );
    }

    @ParameterizedTest
    @EnumSource(ActionType.class)
    void shouldMapWorkloadRequestToDomain(ActionType action) {
        var result = mapper.toDomain(request(action, true));

        assertEquals("Jane.Smith", result.trainer().username());
        assertEquals("Jane", result.trainer().firstName());
        assertEquals("Smith", result.trainer().lastName());
        assertTrue(result.trainer().active());

        assertEquals(DATE, result.trainingDate());
        assertEquals(60L, result.durationMinutes());
        assertEquals(action, result.actionType());
        assertEquals(YearMonth.of(2026, 12), result.period());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldPreserveTrainerActiveStatus(boolean active) {
        var result = mapper.toDomain(request(ActionType.ADD, active));

        assertEquals(active, result.trainer().active());
    }

    @Test
    void shouldReturnNullWhenMappingNullRequest() {
        assertNull(mapper.toDomain(null));
    }
}