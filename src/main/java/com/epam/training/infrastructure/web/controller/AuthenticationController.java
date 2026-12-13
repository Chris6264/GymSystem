package com.epam.training.infrastructure.web.controller;

import com.epam.training.application.dto.AuthenticationRequest;
import com.epam.training.application.facade.GymFacade;
import com.epam.training.infrastructure.web.dto.request.ChangePasswordRequest;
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
public class AuthenticationController {

    private final GymFacade gymFacade;

    @GetMapping("/login")
    public ResponseEntity<Void> login(AuthenticationRequest request) {
        gymFacade.authenticate(request.username(), request.password());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(AuthenticationRequest request, @Valid @RequestBody ChangePasswordRequest passwordRequest) {
        gymFacade.changePassword(request.username(), request.password(), passwordRequest.newPassword());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).build();
    }
}