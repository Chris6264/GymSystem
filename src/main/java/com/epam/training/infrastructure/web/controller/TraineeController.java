package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TraineeProfile;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainee;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeUpdateRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeUpdateResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TraineeWebMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainees")
public class TraineeController {
    private final GymFacade gymFacade;
    private final TraineeWebMapper traineeWebMapper;
    private final RegistrationWebMapper registrationWebMapper;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee trainee = traineeWebMapper.toDomain(request);
        ProfileCreationResult<Trainee> result = gymFacade.createTrainee(trainee);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registrationWebMapper.toResponse(result));
    }

    @GetMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> getProfile(AuthenticationRequest request, @PathVariable String username) {
        TraineeProfile profile = gymFacade.selectTrainee(request, username)
                .orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(traineeWebMapper.toProfileResponse(profile));
    }

    @PutMapping("/{username}")
    public ResponseEntity<TraineeUpdateResponse> updateProfile(AuthenticationRequest request, @PathVariable String username, @Valid @RequestBody TraineeUpdateRequest updateRequest) {
        TraineeProfile profile = gymFacade.updateTrainee(request, username, traineeWebMapper.toProfileUpdate(updateRequest));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(traineeWebMapper.toUpdateResponse(profile));
    }

    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteProfile(AuthenticationRequest request, @PathVariable String username) {
        gymFacade.deleteTrainee(request, username);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> updateStatus(AuthenticationRequest request, @PathVariable String username,
                                             @Valid @RequestBody ProfileStatusRequest statusRequest) {
        if (statusRequest.isActive()) gymFacade.activateTrainee(request, username);
        else gymFacade.deactivateTrainee(request, username);
        return ResponseEntity.ok().build();
    }
}