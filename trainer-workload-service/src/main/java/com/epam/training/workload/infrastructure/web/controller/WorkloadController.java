package com.epam.training.workload.infrastructure.web.controller;

import com.epam.training.workload.application.port.in.WorkloadUseCase;
import com.epam.training.workload.infrastructure.web.dto.request.WorkloadUpdateRequest;
import com.epam.training.workload.infrastructure.web.dto.response.MonthlyWorkloadResponse;
import com.epam.training.workload.infrastructure.web.mapper.WorkloadWebMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.Year;
import java.time.YearMonth;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorkloadController {
    private final WorkloadUseCase workloadUseCase;
    private final WorkloadWebMapper mapper;

    @PostMapping("/workloads")
    public ResponseEntity<Void> updateWorkload(@Valid @RequestBody WorkloadUpdateRequest request){
        workloadUseCase.updateWorkload(mapper.toDomain(request));

        return ResponseEntity.ok().build();
    }

    @GetMapping("/trainers/{username}/workload")
    public ResponseEntity<MonthlyWorkloadResponse> getMonthlyWorkload(@PathVariable @NotBlank @Size(max = 100) String username, @RequestParam @Min(Year.MIN_VALUE) @Max(Year.MAX_VALUE) int year, @RequestParam @Min(1) @Max(12) int month) {
        YearMonth period = YearMonth.of(year, month);

        long duration = workloadUseCase.getMonthlyDuration(username, period);

        return ResponseEntity.ok(new MonthlyWorkloadResponse(username, year, month, duration));
    }
}