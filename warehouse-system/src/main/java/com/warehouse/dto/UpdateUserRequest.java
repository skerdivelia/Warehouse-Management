package com.warehouse.dto;

import com.warehouse.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateUserRequest {
    @NotBlank @Email
    private String email;

    // Optional: leave null/blank to keep the current password unchanged.
    private String password;

    @NotNull
    private Role role;
}
