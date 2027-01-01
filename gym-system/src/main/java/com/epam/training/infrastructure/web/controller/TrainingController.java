package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.dto.request.AddTrainingRequest;
import com.epam.training.infrastructure.web.mapper.TrainingWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/trainings")
@Tag(name = "Trainings", description = "Training session management")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class TrainingController {

    private final GymFacade gymFacade;
    private final TrainingWebMapper trainingWebMapper;

    @Operation(summary = "Add training", description = "Creates a training session for a trainee. Only the authenticated trainer can create their own sessions.")
    @ApiResponse(responseCode = "200", description = "Training created successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @ApiResponse(responseCode = "403", ref = "#/components/responses/Forbidden")
    @ApiResponse(responseCode = "404", ref = "#/components/responses/NotFound")
    @PostMapping
    public ResponseEntity<Void> addTraining(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Valid @RequestBody AddTrainingRequest trainingRequest) {
        gymFacade.createTraining(user, trainingWebMapper.toCreationRequest(trainingRequest));

        return ResponseEntity.ok().build();
    }
}