package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User authentication and password management")
@SecurityRequirement(name = "basicAuth")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class AuthenticationController {

    private final GymFacade gymFacade;

    @Operation(summary = "Authenticate user", description = "Validates the credentials of an active registered trainer or trainee.")
    @ApiResponse(responseCode = "200", description = "Authentication successful", content = @Content)
    @GetMapping("/login")
    public ResponseEntity<Void> login(@Parameter(hidden = true) AuthenticationRequest request) {
        gymFacade.authenticate(request.username(), request.password());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @Operation(summary = "Change password", description = "Changes the password of an authenticated active user.")
    @ApiResponse(responseCode = "200", description = "Password changed successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @Parameter(hidden = true) AuthenticationRequest request,
            @Valid @RequestBody ChangePasswordRequest passwordRequest) {

        gymFacade.changePassword(request.username(), request.password(), passwordRequest.newPassword());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }
}