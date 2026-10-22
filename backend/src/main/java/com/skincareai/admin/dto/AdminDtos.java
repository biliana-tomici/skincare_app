package com.skincareai.admin.dto;

import java.time.Instant;
import java.util.Map;

import com.skincareai.forum.ContentStatus;
import com.skincareai.forum.Report;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.Role;
import com.skincareai.user.dto.AuthorSummary;

import jakarta.validation.constraints.NotNull;

public final class AdminDtos {

    private AdminDtos() {
    }

    public record StatsResponse(long totalUsers, long adminUsers, long totalAnalyses, long totalPosts,
                                long hiddenPosts, long totalComments, long openReports,
                                Map<SkinType, Long> analysesBySkinType, Map<SkinConcern, Long> analysesByCondition) {
    }

    /** Both fields are optional; only provided ones are applied. */
    public record UpdateUserRequest(Role role, Boolean enabled) {
    }

    public record ContentStatusRequest(@NotNull ContentStatus status) {
    }

    public record ResolveReportRequest(@NotNull Report.Status status, boolean hideContent) {
    }

    /**
     * A report together with a preview of the reported content. {@code postId} is the post itself for POST reports
     * and the parent post for COMMENT reports; preview fields are null if the content no longer exists.
     */
    public record AdminReportResponse(Long id, Report.TargetType targetType, Long targetId, Long postId,
                                      String targetPreview, ContentStatus targetStatus, AuthorSummary targetAuthor,
                                      String reason, Report.Status status, AuthorSummary reporter,
                                      AuthorSummary resolvedBy, Instant resolvedAt, Instant createdAt) {
    }
}
