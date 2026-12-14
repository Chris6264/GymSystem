package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.web.dto.request.*;
import com.epam.training.infrastructure.web.dto.response.*;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TraineeWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainerWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainingWebMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainees")
public class TraineeController {

    private final GymFacade gymFacade;
    private final TraineeWebMapper traineeWebMapper;
    private final TrainerWebMapper trainerWebMapper;
    private final TrainingWebMapper trainingWebMapper;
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
    public ResponseEntity<TraineeUpdateResponse> updateProfile(AuthenticationRequest request, @PathVariable String username,
                                                               @Valid @RequestBody TraineeUpdateRequest updateRequest) {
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

    @GetMapping("/{username}/unassigned-trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> getUnassignedTrainers(AuthenticationRequest request, @PathVariable String username) {
        List<Trainer> trainers = gymFacade.getUnassignedTrainers(request, username);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toSummaryResponseList(trainers));
    }

    @PutMapping("/{username}/trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> updateTrainers(AuthenticationRequest request, @PathVariable String username,
                                                                       @Valid @RequestBody TrainerAssignmentUpdateRequest assignmentRequest) {
        TrainerAssignmentRequest assignment = traineeWebMapper.toAssignmentRequest(assignmentRequest);
        List<Trainer> trainers = gymFacade.updateTraineeTrainers(request, username, assignment);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toSummaryResponseList(trainers));
    }

    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TraineeTrainingResponse>> getTrainings(AuthenticationRequest request, @PathVariable String username,
                                                                      @Valid @ModelAttribute TraineeTrainingFilterRequest filters) {
        TraineeTrainingCriteria criteria = trainingWebMapper.toCriteria(filters);
        List<TrainingSummary> trainings = gymFacade.getTraineeTrainings(request, username, criteria);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainingWebMapper.toTraineeResponseList(trainings));
    }
}