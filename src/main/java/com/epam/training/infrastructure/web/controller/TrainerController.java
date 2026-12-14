package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerUpdateRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerUpdateResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainerWebMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainers")
public class TrainerController {
    private final GymFacade gymFacade;
    private final TrainerWebMapper trainerWebMapper;
    private final RegistrationWebMapper registrationWebMapper;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer trainer = trainerWebMapper.toDomain(request);
        ProfileCreationResult<Trainer> result = gymFacade.createTrainer(trainer);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registrationWebMapper.toResponse(result));
    }

    @GetMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> getProfile(AuthenticationRequest request, @PathVariable String username) {
        TrainerProfile profile = gymFacade.selectTrainer(request, username)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toProfileResponse(profile));
    }

    @PutMapping("/{username}")
    public ResponseEntity<TrainerUpdateResponse> updateProfile(AuthenticationRequest request, @PathVariable String username,
                                                               @Valid @RequestBody TrainerUpdateRequest updateRequest) {
        TrainerProfile profile = gymFacade.updateTrainer(request, username, trainerWebMapper.toProfileUpdate(updateRequest));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toUpdateResponse(profile));
    }

    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> updateStatus(AuthenticationRequest request, @PathVariable String username,
                                             @Valid @RequestBody ProfileStatusRequest statusRequest) {
        if (statusRequest.isActive()) gymFacade.activateTrainer(request, username);
        else gymFacade.deactivateTrainer(request, username);
        return ResponseEntity.ok().build();
    }
}