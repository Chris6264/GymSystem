package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.dto.ProfileCreationResult;
import com.epam.training.application.dto.TrainerProfile;
import com.epam.training.application.dto.TrainerTrainingCriteria;
import com.epam.training.application.dto.TrainingSummary;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerTrainingFilterRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerUpdateRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerTrainingResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerUpdateResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainerWebMapper;
import com.epam.training.infrastructure.web.mapper.TrainingWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainers")
@Tag(name = "Trainers", description = "Trainer registration, profile management and training sessions")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class TrainerController {

    private final GymFacade gymFacade;
    private final TrainerWebMapper trainerWebMapper;
    private final RegistrationWebMapper registrationWebMapper;
    private final TrainingWebMapper trainingWebMapper;

    @Operation(summary = "Register trainer", description = "Creates a trainer profile and generates unique credentials.")
    @ApiResponse(responseCode = "200", description = "Trainer registered successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer trainer = trainerWebMapper.toDomain(request);
        ProfileCreationResult<Trainer> result = gymFacade.createTrainer(trainer);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registrationWebMapper.toResponse(result));
    }

    @Operation(summary = "Get trainer profile", description = "Returns the authenticated trainer's profile and assigned trainees.")
    @SecurityRequirement(name = "basicAuth")
    @ApiResponse(responseCode = "200", description = "Trainer profile retrieved successfully")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @GetMapping("/{username}")
    public ResponseEntity<TrainerProfileResponse> getProfile(
            @Parameter(hidden = true) AuthenticationRequest request,
            @Parameter(description = "Trainer username", example = "Daniel.Smith") @PathVariable String username) {

        TrainerProfile profile = gymFacade.selectTrainer(request, username)
                .orElseThrow(() -> new ResourceNotFoundException("Trainer not found"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toProfileResponse(profile));
    }

    @Operation(summary = "Update trainer profile", description = "Updates personal information and active status. Username and specialization cannot be modified.")
    @SecurityRequirement(name = "basicAuth")
    @ApiResponse(responseCode = "200", description = "Trainer profile updated successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @PutMapping("/{username}")
    public ResponseEntity<TrainerUpdateResponse> updateProfile(
            @Parameter(hidden = true) AuthenticationRequest request,
            @Parameter(description = "Trainer username", example = "Daniel.Smith") @PathVariable String username,
            @Valid @RequestBody TrainerUpdateRequest updateRequest) {

        TrainerProfile profile = gymFacade.updateTrainer(request, username, trainerWebMapper.toProfileUpdate(updateRequest));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toUpdateResponse(profile));
    }

    @Operation(summary = "Change trainer status", description = "Activates or deactivates a trainer profile. Repeating the current status results in a conflict.")
    @SecurityRequirement(name = "basicAuth")
    @ApiResponse(responseCode = "200", description = "Trainer status updated successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> updateStatus(
            @Parameter(hidden = true) AuthenticationRequest request,
            @Parameter(description = "Trainer username", example = "Daniel.Smith") @PathVariable String username,
            @Valid @RequestBody ProfileStatusRequest statusRequest) {

        if (statusRequest.isActive()) gymFacade.activateTrainer(request, username);
        else gymFacade.deactivateTrainer(request, username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get trainer trainings", description = "Returns the authenticated trainer's training sessions with optional search filters.")
    @SecurityRequirement(name = "basicAuth")
    @ApiResponse(responseCode = "200", description = "Training sessions retrieved successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TrainerTrainingResponse>> getTrainings(
            @Parameter(hidden = true) AuthenticationRequest request,
            @Parameter(description = "Trainer username", example = "Daniel.Smith") @PathVariable String username,
            @ParameterObject @Valid @ModelAttribute TrainerTrainingFilterRequest filters) {

        TrainerTrainingCriteria criteria = trainingWebMapper.toCriteria(filters);
        List<TrainingSummary> trainings = gymFacade.getTrainerTrainings(request, username, criteria);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainingWebMapper.toTrainerResponseList(trainings));
    }
}