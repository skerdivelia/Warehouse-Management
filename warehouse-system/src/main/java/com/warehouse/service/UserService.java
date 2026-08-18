package com.warehouse.service;

import com.warehouse.dto.CreateUserRequest;
import com.warehouse.dto.UpdateUserRequest;
import com.warehouse.entity.User;
import com.warehouse.enums.Role;
import com.warehouse.exception.ResourceNotFoundException;
import com.warehouse.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<User> findAll() {
        return userRepository.findAll();
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    @Transactional
    public User create(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new IllegalArgumentException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .enabled(true)
                .build();
        User saved = userRepository.save(user);
        log.info("Admin created user '{}' with role {}", saved.getUsername(), saved.getRole());
        return saved;
    }

    @Transactional
    public User update(Long id, UpdateUserRequest request) {
        User user = findById(id);

        boolean emailChanged = !user.getEmail().equalsIgnoreCase(request.getEmail());
        if (emailChanged && userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered to another user");
        }

        if (request.getRole() != Role.SYSTEM_ADMIN) {
            assertNotLastActiveAdmin(user, "changed to a different role");
        }

        user.setEmail(request.getEmail());
        user.setRole(request.getRole());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        User saved = userRepository.save(user);
        log.info("Admin updated user '{}'", saved.getUsername());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        User user = findById(id);
        assertNotLastActiveAdmin(user, "deleted");
        userRepository.delete(user);
        log.info("Deleted user '{}'", user.getUsername());
    }

    @Transactional
    public User setEnabled(Long id, boolean enabled) {
        User user = findById(id);
        if (!enabled) {
            assertNotLastActiveAdmin(user, "disabled");
        }
        user.setEnabled(enabled);
        return userRepository.save(user);
    }

    /**
     * DataInitializer only seeds when the user table is empty, so losing the last usable
     * SYSTEM_ADMIN locks every admin function out of the system permanently.
     */
    private void assertNotLastActiveAdmin(User user, String action) {
        if (user.getRole() != Role.SYSTEM_ADMIN || !user.isEnabled()) {
            return;
        }
        long remainingAdmins = userRepository.countByRoleAndEnabledTrue(Role.SYSTEM_ADMIN) - 1;
        if (remainingAdmins < 1) {
            throw new IllegalArgumentException(
                    "The last active SYSTEM_ADMIN cannot be " + action
                            + " - create another admin account first");
        }
    }
}
