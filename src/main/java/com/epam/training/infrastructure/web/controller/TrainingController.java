package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.TrainingCreationRequest;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.dto.request.AddTrainingRequest;
import com.epam.training.infrastructure.web.mapper.TrainingWebMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainings")
public class TrainingController {
    private final GymFacade gymFacade;
    private final TrainingWebMapper trainingWebMapper;

    @PostMapping
    public ResponseEntity<Void> addTraining(AuthenticationRequest request, @Valid @RequestBody AddTrainingRequest trainingRequest) {
        TrainingCreationRequest training = trainingWebMapper.toCreationRequest(trainingRequest);
        gymFacade.createTraining(request, training);
        return ResponseEntity.ok().build();
    }
}