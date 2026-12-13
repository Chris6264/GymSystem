package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainerWebMapper;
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
@RequestMapping("/api/trainers")
public class TrainerController {
    private final GymFacade gymFacade;
    private final TrainerWebMapper trainerWebMapper;
    private final RegistrationWebMapper registrationWebMapper;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TrainerRegistrationRequest request){
        Trainer trainer = trainerWebMapper.toDomain(request);
        ProfileCreationResult<Trainer> result = gymFacade.createTrainer(trainer);
        RegistrationResponse response = registrationWebMapper.toResponse(result);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
    }
}
