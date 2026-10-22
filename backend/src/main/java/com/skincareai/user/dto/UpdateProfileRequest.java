package com.skincareai.user.dto;

import org.hibernate.validator.constraints.URL;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 100) String displayName,
        @URL @Size(max = 1000) String avatarUrl,
        @Size(min = 8, max = 100) String newPassword,
        String currentPassword) {
}
