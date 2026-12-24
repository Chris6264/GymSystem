package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AccessToken;
import com.epam.training.application.dto.AuthenticatedUser;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
import com.epam.training.infrastructure.web.dto.request.LoginRequest;
import com.epam.training.infrastructure.web.dto.response.LoginResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User authentication and password management")
@ApiResponse(responseCode = "401", ref = "#/components/responses/Unauthorized")
@ApiResponse(responseCode = "500", ref = "#/components/responses/InternalServerError")
public class AuthenticationController {

    private final GymFacade gymFacade;

    @Operation(summary = "Login", description = "Authenticates a user and issues a JWT access token.")
    @ApiResponse(responseCode = "200", description = "Authentication successful")
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AccessToken token = gymFacade.login(request.username(), request.password());

        LoginResponse response = new LoginResponse(token.token(), "Bearer", token.expiresIn());

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
    }

    @Operation(summary = "Change password", description = "Changes the password of an authenticated active user after verifying the current password.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Password changed successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @PutMapping(value = "/password", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> changePassword(@Parameter(hidden = true) @AuthenticationPrincipal(expression = "authenticatedUser") AuthenticatedUser user, @Valid @RequestBody ChangePasswordRequest passwordRequest) {
        gymFacade.changePassword(user, passwordRequest.currentPassword(), passwordRequest.newPassword());

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @Operation(summary = "Reactivate user", description = "Reactivates an inactive user after verifying their credentials.")
    @ApiResponse(responseCode = "200", description = "User reactivated successfully", content = @Content)
    @ApiResponse(responseCode = "400", ref = "#/components/responses/BadRequest")
    @ApiResponse(responseCode = "409", ref = "#/components/responses/Conflict")
    @PostMapping(value = "/reactivate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> reactivate(@Valid @RequestBody LoginRequest request) {
        gymFacade.reactivate(request.username(), request.password());

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @Operation(summary = "Logout", description = "Revokes the JWT access token used to authenticate the request.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponse(responseCode = "200", description = "Access token revoked successfully", content = @Content)
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Parameter(hidden = true) @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication) {
        Jwt jwt = authentication.getToken();

        gymFacade.logout(jwt.getId(), jwt.getExpiresAt());

        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }
}