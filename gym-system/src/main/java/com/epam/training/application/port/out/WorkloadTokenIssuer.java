package com.epam.training.application.port.out;

import com.epam.training.application.security.WorkloadScope;

public interface WorkloadTokenIssuer {

    String issue(WorkloadScope scope);
}