package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.*;
import com.epam.training.application.exception.ResourceNotFoundException;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.Trainee;
import com.epam.training.domain.model.Trainer;
import com.epam.training.infrastructure.web.dto.request.ProfileStatusRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeRegistrationRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeTrainingFilterRequest;
import com.epam.training.infrastructure.web.dto.request.TraineeUpdateRequest;
import com.epam.training.infrastructure.web.dto.request.TrainerAssignmentUpdateRequest;
import com.epam.training.infrastructure.web.dto.response.RegistrationResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeProfileResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeTrainingResponse;
import com.epam.training.infrastructure.web.dto.response.TraineeUpdateResponse;
import com.epam.training.infrastructure.web.dto.response.TrainerSummaryResponse;
import com.epam.training.infrastructure.web.mapper.RegistrationWebMapper;
import com.epam.training.infrastructure.web.mapper.TraineeWebMapper;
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
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainees")
@Tag(name = "Trainees", description = "Trainee registration, profile management, trainer assignments and training sessions")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class TraineeController {

    private final GymFacade gymFacade;
    private final TraineeWebMapper traineeWebMapper;
    private final TrainerWebMapper trainerWebMapper;
    private final RegistrationWebMapper registrationWebMapper;
    private final TrainingWebMapper trainingWebMapper;

    @Operation(summary = "Register trainee", description = "Creates a trainee profile, generates unique credentials and issues a JWT access token.")
    @ApiResponse(responseCode = "200", description = "Trainee registered successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee trainee = traineeWebMapper.toDomain(request);
        RegistrationResult result = gymFacade.registerTrainee(trainee);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(registrationWebMapper.toResponse(result));
    }

    @Operation(summary = "Get trainee profile", description = "Returns the authenticated trainee's profile and assigned trainers.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Trainee profile retrieved successfully")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @GetMapping("/{username}")
    public ResponseEntity<TraineeProfileResponse> getProfile(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username) {
        TraineeProfile profile = gymFacade.selectTrainee(user, username).orElseThrow(() -> new ResourceNotFoundException("Trainee not found"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(traineeWebMapper.toProfileResponse(profile));
    }

    @Operation(summary = "Update trainee profile", description = "Updates personal information and active status. The username cannot be modified.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Trainee profile updated successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @PutMapping("/{username}")
    public ResponseEntity<TraineeUpdateResponse> updateProfile(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username, @Valid @RequestBody TraineeUpdateRequest updateRequest) {
        TraineeProfile profile = gymFacade.updateTrainee(user, username, traineeWebMapper.toProfileUpdate(updateRequest));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(traineeWebMapper.toUpdateResponse(profile));
    }

    @Operation(summary = "Delete trainee profile", description = "Permanently deletes the trainee, associated user account, training sessions and trainer assignments. Assigned trainer profiles are preserved.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Trainee profile deleted successfully", content = @Content)
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @DeleteMapping("/{username}")
    public ResponseEntity<Void> deleteProfile(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username) {
        gymFacade.deleteTrainee(user, username);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Change trainee status", description = "Activates or deactivates a trainee profile. Repeating the current status results in a conflict.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Trainee status updated successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @PatchMapping("/{username}/status")
    public ResponseEntity<Void> updateStatus(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username, @Valid @RequestBody ProfileStatusRequest statusRequest) {
        if (statusRequest.isActive()) gymFacade.activateTrainee(user, username);
        else gymFacade.deactivateTrainee(user, username);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Get unassigned trainers", description = "Returns active trainers that are not currently assigned to the authenticated trainee.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Available trainers retrieved successfully")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @GetMapping("/{username}/unassigned-trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> getUnassignedTrainers(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username) {
        List<Trainer> trainers = gymFacade.getUnassignedTrainers(user, username);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toSummaryResponseList(trainers));
    }

    @Operation(summary = "Update trainee trainers", description = "Replaces the trainee's assigned trainer list. An empty list removes all current assignments.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Trainer assignments updated successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @PutMapping("/{username}/trainers")
    public ResponseEntity<List<TrainerSummaryResponse>> updateTrainers(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username, @Valid @RequestBody TrainerAssignmentUpdateRequest assignmentRequest) {
        List<Trainer> trainers = gymFacade.updateTraineeTrainers(user, username, traineeWebMapper.toAssignmentRequest(assignmentRequest));

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainerWebMapper.toSummaryResponseList(trainers));
    }

    @Operation(summary = "Get trainee trainings", description = "Returns the authenticated trainee's training sessions with optional search filters.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Training sessions retrieved successfully")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @GetMapping("/{username}/trainings")
    public ResponseEntity<List<TraineeTrainingResponse>> getTrainings(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Parameter(description = "Trainee username", example = "Emily.Smith") @PathVariable String username, @ParameterObject @Valid @ModelAttribute TraineeTrainingFilterRequest filters) {
        TraineeTrainingCriteria criteria = trainingWebMapper.toCriteria(filters);
        List<TrainingSummary> trainings = gymFacade.getTraineeTrainings(user, username, criteria);

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainingWebMapper.toTraineeResponseList(trainings));
    }
}