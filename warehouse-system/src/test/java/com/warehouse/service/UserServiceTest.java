package com.warehouse.service;

import com.warehouse.dto.CreateUserRequest;
import com.warehouse.dto.UpdateUserRequest;
import com.warehouse.entity.User;
import com.warehouse.enums.Role;
import com.warehouse.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createRejectsDuplicateUsername() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("admin");
        request.setEmail("a@test.com");
        request.setPassword("secret");
        request.setRole(Role.CLIENT);

        when(userRepository.existsByUsername("admin")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Username already taken");
    }

    @Test
    void createEncodesPassword() {
        CreateUserRequest request = new CreateUserRequest();
        request.setUsername("newuser");
        request.setEmail("new@test.com");
        request.setPassword("plain");
        request.setRole(Role.WAREHOUSE_MANAGER);

        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@test.com")).thenReturn(false);
        when(passwordEncoder.encode("plain")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = userService.create(request);

        assertThat(created.getPassword()).isEqualTo("encoded");
        assertThat(created.getRole()).isEqualTo(Role.WAREHOUSE_MANAGER);
    }

    @Test
    void deleteBlocksLastActiveAdmin() {
        User admin = User.builder()
                .id(1L)
                .username("admin")
                .role(Role.SYSTEM_ADMIN)
                .enabled(true)
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.countByRoleAndEnabledTrue(Role.SYSTEM_ADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> userService.delete(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("last active SYSTEM_ADMIN");

        verify(userRepository, never()).delete(any());
    }

    @Test
    void updateCanResetPassword() {
        User admin = User.builder()
                .id(1L)
                .username("admin")
                .email("admin@test.com")
                .role(Role.SYSTEM_ADMIN)
                .enabled(true)
                .password("old")
                .build();
        UpdateUserRequest request = new UpdateUserRequest();
        request.setEmail("admin@test.com");
        request.setRole(Role.SYSTEM_ADMIN);
        request.setPassword("newpass");

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(passwordEncoder.encode("newpass")).thenReturn("encoded-new");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User updated = userService.update(1L, request);

        assertThat(updated.getPassword()).isEqualTo("encoded-new");
    }
}
