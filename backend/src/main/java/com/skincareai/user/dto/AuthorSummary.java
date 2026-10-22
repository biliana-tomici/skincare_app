package com.skincareai.user.dto;

import com.skincareai.user.User;

public record AuthorSummary(Long id, String displayName, String avatarUrl) {

    public static AuthorSummary from(User user) {
        return new AuthorSummary(user.getId(), user.getDisplayName(), user.getAvatarUrl());
    }
}
