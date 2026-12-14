package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.web.dto.response.TrainingTypeResponse;
import com.epam.training.infrastructure.web.mapper.TrainingTypeWebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/training-types")
public class TrainingTypeController {

    private final GymFacade gymFacade;
    private final TrainingTypeWebMapper trainingTypeWebMapper;

    @GetMapping
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(AuthenticationRequest request) {
        List<TrainingType> trainingTypes = gymFacade.getTrainingTypes(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainingTypeWebMapper.toResponseList(trainingTypes));
    }
}