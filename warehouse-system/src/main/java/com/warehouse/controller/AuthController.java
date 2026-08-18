package com.warehouse.controller;

import com.warehouse.dto.AuthResponse;
import com.warehouse.dto.CreateUserRequest;
import com.warehouse.dto.ForgotPasswordRequest;
import com.warehouse.dto.LoginRequest;
import com.warehouse.dto.ResetPasswordRequest;
import com.warehouse.service.AuthService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Thin HTTP adapter: request in, response out. All business logic
 * (validation, password hashing, token generation) lives in AuthService.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Login, self-registration, and password reset")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, String>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        authService.forgotPassword(request);

        // Same response whether or not the email exists, so this endpoint can't be used
        // to discover which emails are registered in the system.
        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "If that email is registered, a password reset token has been generated."
                )
        );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        authService.resetPassword(request);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Password has been reset successfully."
                )
        );
    }
}
