package com.skincareai.user.dto;

import java.time.Instant;

import com.skincareai.user.AuthProvider;
import com.skincareai.user.Role;
import com.skincareai.user.User;

public record UserResponse(Long id, String email, String displayName, String avatarUrl, Role role,
                           AuthProvider provider, boolean enabled, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getAvatarUrl(),
                user.getRole(), user.getProvider(), user.isEnabled(), user.getCreatedAt());
    }
}
