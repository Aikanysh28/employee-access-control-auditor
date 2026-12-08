package com.company.accessauditor.security.controller;

import com.company.accessauditor.common.security.AuthenticatedUser;
import com.company.accessauditor.security.dto.ChangePasswordRequest;
import com.company.accessauditor.security.dto.CurrentUserResponse;
import com.company.accessauditor.security.dto.LoginRequest;
import com.company.accessauditor.security.dto.TokenResponse;
import com.company.accessauditor.security.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return authService.describe(currentUser);
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(currentUser, request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent().build();
    }
}
