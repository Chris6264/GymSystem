package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TraineeWebMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainees")
public class TraineeController {
    private final GymFacade gymFacade;
    private final TraineeWebMapper traineeWebMapper;
    private final RegistrationWebMapper registrationWebMapper;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request){
        Trainee trainee = traineeWebMapper.toDomain(request);
        ProfileCreationResult<Trainee> result = gymFacade.createTrainee(trainee);
        RegistrationResponse response = registrationWebMapper.toResponse(result);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
    }
}
