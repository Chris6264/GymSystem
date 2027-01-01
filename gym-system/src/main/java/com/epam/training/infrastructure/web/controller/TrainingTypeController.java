package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.domain.model.TrainingType;
import com.epam.training.infrastructure.web.dto.response.TrainingTypeResponse;
import com.epam.training.infrastructure.web.mapper.TrainingTypeWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/training-types")
@Tag(name = "Training Types", description = "Read-only training type catalog")
@SecurityRequirement(name = "bearerAuth")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class TrainingTypeController {

    private final GymFacade gymFacade;
    private final TrainingTypeWebMapper trainingTypeWebMapper;

    @Operation(summary = "Get training types", description = "Returns the available training types.")
    @ApiResponse(responseCode = "200", description = "Training types retrieved successfully")
    @ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
    @GetMapping
    public ResponseEntity<List<TrainingTypeResponse>> getTrainingTypes(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user) {
        List<TrainingType> trainingTypes = gymFacade.getTrainingTypes(user);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(trainingTypeWebMapper.toResponseList(trainingTypes));
    }
}