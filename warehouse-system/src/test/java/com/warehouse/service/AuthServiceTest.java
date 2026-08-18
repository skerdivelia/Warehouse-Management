package com.warehouse.service;

import com.warehouse.dto.CreateUserRequest;
import com.warehouse.dto.ForgotPasswordRequest;
import com.warehouse.dto.LoginRequest;
import com.warehouse.dto.ResetPasswordRequest;
import com.warehouse.entity.User;
import com.warehouse.enums.Role;
import com.warehouse.repository.UserRepository;
import com.warehouse.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = User.builder()
                .id(1L)
                .username("manager")
                .email("manager@warehouse.com")
                .password("hashed")
                .role(Role.WAREHOUSE_MANAGER)
                .enabled(true)
                .build();
    }

    // =========================================================
    // LOGIN
    // =========================================================

    @Test
    void loginSucceedsAndReturnsTokenForValidCredentials() {

        LoginRequest request = new LoginRequest();
        request.setUsername("manager");
        request.setPassword("manager123");

        when(userRepository.findByUsername("manager"))
                .thenReturn(Optional.of(sampleUser));

        when(jwtUtil.generateToken(sampleUser))
                .thenReturn("fake-jwt-token");

        var response = authService.login(request);

        assertThat(response.getToken())
                .isEqualTo("fake-jwt-token");

        assertThat(response.getUsername())
                .isEqualTo("manager");

        assertThat(response.getRole())
                .isEqualTo("WAREHOUSE_MANAGER");

        verify(authenticationManager)
                .authenticate(any());
    }

    @Test
    void loginPropagatesBadCredentialsException() {

        LoginRequest request = new LoginRequest();
        request.setUsername("manager");
        request.setPassword("wrong-password");

        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager)
                .authenticate(any());

        assertThatThrownBy(() ->
                authService.login(request)
        )
                .isInstanceOf(BadCredentialsException.class);
    }

    // =========================================================
    // REGISTER
    // =========================================================

    @Test
    void registerRejectsDuplicateUsername() {

        CreateUserRequest request = new CreateUserRequest();

        request.setUsername("manager");
        request.setEmail("new@warehouse.com");
        request.setPassword("pw12345");
        request.setRole(Role.CLIENT);

        when(userRepository.existsByUsername("manager"))
                .thenReturn(true);

        assertThatThrownBy(() ->
                authService.register(request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username already taken");

        verify(userRepository, never())
                .save(any());
    }

    @Test
    void registerAlwaysAssignsClientRoleRegardlessOfRequestedRole() {

        CreateUserRequest request = new CreateUserRequest();

        request.setUsername("newuser");
        request.setEmail("new@warehouse.com");
        request.setPassword("pw12345");
        request.setRole(Role.SYSTEM_ADMIN);

        when(userRepository.existsByUsername("newuser"))
                .thenReturn(false);

        when(userRepository.existsByEmail("new@warehouse.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("pw12345"))
                .thenReturn("hashed-pw");

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(jwtUtil.generateToken(any()))
                .thenReturn("fake-jwt-token");

        var response = authService.register(request);

        assertThat(response.getRole())
                .isEqualTo("CLIENT");

        verify(userRepository)
                .save(argThat(u ->
                        u.getRole() == Role.CLIENT
                ));
    }

    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @Test
    void resetPasswordSucceedsWithValidTokenAndConsumesIt() {

        sampleUser.setResetToken("valid-token");
        sampleUser.setResetTokenExpiry(LocalDateTime.now().plusMinutes(10));

        ResetPasswordRequest request =
                new ResetPasswordRequest();

        request.setToken("valid-token");
        request.setNewPassword("newpass123");

        when(userRepository.findByResetToken("valid-token"))
                .thenReturn(Optional.of(sampleUser));

        when(passwordEncoder.encode("newpass123"))
                .thenReturn("hashed-new-pw");

        when(userRepository.save(any(User.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        authService.resetPassword(request);

        verify(passwordEncoder)
                .encode("newpass123");

        // Token is cleared so it cannot be replayed.
        verify(userRepository).save(argThat(user ->
                "hashed-new-pw".equals(user.getPassword())
                        && user.getResetToken() == null
                        && user.getResetTokenExpiry() == null
        ));
    }

    @Test
    void resetPasswordRejectsUnknownToken() {

        ResetPasswordRequest request =
                new ResetPasswordRequest();

        request.setToken("no-such-token");
        request.setNewPassword("newpass123");

        when(userRepository.findByResetToken("no-such-token"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                authService.resetPassword(request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "Invalid or expired reset token"
                );

        verify(passwordEncoder, never())
                .encode(anyString());

        verify(userRepository, never())
                .save(any());
    }

    @Test
    void resetPasswordRejectsExpiredToken() {

        sampleUser.setResetToken("stale-token");
        sampleUser.setResetTokenExpiry(LocalDateTime.now().minusMinutes(1));

        ResetPasswordRequest request =
                new ResetPasswordRequest();

        request.setToken("stale-token");
        request.setNewPassword("newpass123");

        when(userRepository.findByResetToken("stale-token"))
                .thenReturn(Optional.of(sampleUser));

        assertThatThrownBy(() ->
                authService.resetPassword(request)
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(
                        "Invalid or expired reset token"
                );

        verify(userRepository, never())
                .save(any());
    }

    // =========================================================
    // FORGOT PASSWORD
    // =========================================================

    @Test
    void forgotPasswordSetsTokenAndExpiryWhenEmailExists() {

        ForgotPasswordRequest request =
                new ForgotPasswordRequest();

        request.setEmail("manager@warehouse.com");

        when(userRepository.findByEmail(
                "manager@warehouse.com"
        )).thenReturn(Optional.of(sampleUser));

        authService.forgotPassword(request);

        verify(userRepository).save(argThat(user ->
                user.getResetToken() != null
                        && user.getResetTokenExpiry() != null
                        && user.getResetTokenExpiry()
                        .isAfter(LocalDateTime.now())
        ));
    }

    @Test
    void forgotPasswordDoesNothingWhenEmailUnknown() {

        ForgotPasswordRequest request =
                new ForgotPasswordRequest();

        request.setEmail("nobody@nowhere.com");

        when(userRepository.findByEmail(
                "nobody@nowhere.com"
        )).thenReturn(Optional.empty());

        authService.forgotPassword(request);

        verify(userRepository, never())
                .save(any());
    }
}