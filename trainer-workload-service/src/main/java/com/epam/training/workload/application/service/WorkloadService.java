package com.epam.training.workload.application.service;

import com.epam.training.workload.application.exception.WorkloadNotFoundException;
import com.epam.training.workload.application.port.in.WorkloadUseCase;
import com.epam.training.workload.application.port.out.WorkloadDao;
import com.epam.training.workload.domain.exception.ValidationException;
import com.epam.training.workload.domain.exception.WorkloadConflictException;
import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.domain.model.WorkloadChange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.YearMonth;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkloadService implements WorkloadUseCase {

    private final WorkloadDao workloadDao;

    @Override
    public TrainerWorkload updateWorkload(WorkloadChange change) {
        if (change == null) throw new ValidationException("Workload change is required");

        log.debug("Workload update requested. Action: {}, period: {}", change.actionType(), change.period());

        try {
            TrainerWorkload updated = workloadDao.updateAtomically(
                    change.trainer().username(), existing -> existing
                            .orElseGet(() -> TrainerWorkload.empty(change.trainer()))
                            .apply(change)
                );

            log.debug("Workload updated. Action: {}, period: {}, total duration: {} minutes", change.actionType(), change.period(), updated.monthlyDuration(change.period()));

            return updated;
        }catch (WorkloadConflictException exception){
            log.warn("Workload update rejected. Action: {}, period: {}", change.actionType(), change.period());
            throw  exception;
        }
    }

    @Override
    public long getMonthlyDuration(String username, YearMonth period) {
        if (username == null || username.isBlank()) throw new ValidationException("Trainer username is required");

        if (period == null) throw new ValidationException("Workload period is required");

        log.debug("Monthly workload requested. Period: {}", period);

        TrainerWorkload workload = workloadDao.selectByUsername(username).orElseThrow(() -> new WorkloadNotFoundException("Trainer workload not found"));

        long duration = workload.monthlyDuration(period);

        log.debug("Monthly workload retrieved. Period: {}, duration: {} minutes", period, duration);

        return duration;
    }
}