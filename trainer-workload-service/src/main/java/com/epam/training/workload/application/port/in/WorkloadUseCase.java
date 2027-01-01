package com.epam.training.workload.application.port.in;

import com.epam.training.workload.domain.model.TrainerWorkload;
import com.epam.training.workload.domain.model.WorkloadChange;
import java.time.YearMonth;

public interface WorkloadUseCase {
    TrainerWorkload updateWorkload(WorkloadChange change);

    long getMonthlyDuration(String username, YearMonth period);
}
