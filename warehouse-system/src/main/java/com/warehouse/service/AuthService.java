package com.warehouse.service;

import com.warehouse.dto.AuthResponse;
import com.warehouse.dto.CreateUserRequest;
import com.warehouse.dto.ForgotPasswordRequest;
import com.warehouse.dto.LoginRequest;
import com.warehouse.dto.ResetPasswordRequest;
import com.warehouse.entity.User;
import com.warehouse.enums.Role;
import com.warehouse.repository.UserRepository;
import com.warehouse.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Holds all authentication/registration business logic, kept out of the controller
 * so AuthController is a thin HTTP adapter (request in, response out) like every
 * other controller in this app.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private static final int RESET_TOKEN_TTL_MINUTES = 15;

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        } catch (BadCredentialsException ex) {
            log.warn("Failed login attempt for username '{}'", request.getUsername());
            throw ex;
        } catch (DisabledException ex) {
            log.warn("Login attempt on disabled account '{}'", request.getUsername());
            throw ex;
        }

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalStateException("User not found after authentication"));

        String token = jwtUtil.generateToken(user);
        log.info("User '{}' logged in with role {}", user.getUsername(), user.getRole());
        return new AuthResponse(token, user.getUsername(), user.getRole().name());
    }

    @Transactional
    public AuthResponse register(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            log.warn("Registration rejected - username '{}' already taken", request.getUsername());
            throw new IllegalArgumentException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            log.warn("Registration rejected - email '{}' already registered", request.getEmail());
            throw new IllegalArgumentException("Email already registered");
        }

        // Public self-registration always creates a CLIENT account.
        // WAREHOUSE_MANAGER / SYSTEM_ADMIN accounts are created via /api/users by a SYSTEM_ADMIN.
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.CLIENT)
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        log.info("New client self-registered: '{}'", saved.getUsername());

        String token = jwtUtil.generateToken(saved);
        return new AuthResponse(token, saved.getUsername(), saved.getRole().name());
    }

    /**
     * Step 1 of the reset flow: issue a short-lived single-use token for the account.
     * There is no SMTP server in this application, so the token is written to the log -
     * that log line stands in for the email. It is never returned in the HTTP response,
     * and the response is identical whether or not the email exists, so this endpoint
     * cannot be used to discover which emails are registered.
     */
    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.getEmail()).ifPresentOrElse(user -> {
            String token = UUID.randomUUID().toString();
            user.setResetToken(token);
            user.setResetTokenExpiry(LocalDateTime.now().plusMinutes(RESET_TOKEN_TTL_MINUTES));
            userRepository.save(user);
            log.info("Password reset requested for '{}'. Reset token (valid {} min): {}",
                    user.getUsername(), RESET_TOKEN_TTL_MINUTES, token);
        }, () ->
            log.info("Password reset requested for unregistered email '{}'", request.getEmail())
        );
    }

    /**
     * Step 2 of the reset flow: the token is the only thing that authorizes the change,
     * and it is consumed on use so it cannot be replayed.
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByResetToken(request.getToken())
                .orElseThrow(() -> new IllegalArgumentException("Invalid or expired reset token"));

        if (user.getResetTokenExpiry() == null || user.getResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Invalid or expired reset token");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiry(null);
        userRepository.save(user);

        log.info("Password successfully reset for '{}'", user.getUsername());
    }
}
