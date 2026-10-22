package com.skincareai.forum.dto;

import java.time.Instant;

import com.skincareai.forum.ContentStatus;
import com.skincareai.forum.ForumComment;
import com.skincareai.forum.ForumPost;
import com.skincareai.forum.Report;
import com.skincareai.user.dto.AuthorSummary;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ForumDtos {

    private static final int EXCERPT_LENGTH = 200;

    private ForumDtos() {
    }

    public record PostRequest(@NotBlank @Size(max = 200) String title, @NotBlank @Size(max = 10000) String content) {
    }

    public record CommentRequest(@NotBlank @Size(max = 5000) String content) {
    }

    public record ReportRequest(@NotNull Report.TargetType targetType, @NotNull Long targetId,
                                @NotBlank @Size(max = 1000) String reason) {
    }

    public record PostSummary(Long id, String title, String excerpt, AuthorSummary author, ContentStatus status,
                              int likeCount, int commentCount, boolean likedByMe, Instant createdAt) {

        public static PostSummary from(ForumPost p, boolean likedByMe) {
            return new PostSummary(p.getId(), p.getTitle(), excerptOf(p.getContent()), AuthorSummary.from(p.getAuthor()),
                    p.getStatus(), p.getLikeCount(), p.getCommentCount(), likedByMe, p.getCreatedAt());
        }
    }

    public record PostDetail(Long id, String title, String content, AuthorSummary author, ContentStatus status,
                             int likeCount, int commentCount, boolean likedByMe, Instant createdAt,
                             Instant updatedAt) {

        public static PostDetail from(ForumPost p, boolean likedByMe) {
            return new PostDetail(p.getId(), p.getTitle(), p.getContent(), AuthorSummary.from(p.getAuthor()),
                    p.getStatus(), p.getLikeCount(), p.getCommentCount(), likedByMe, p.getCreatedAt(),
                    p.getUpdatedAt());
        }
    }

    public record CommentResponse(Long id, Long postId, String content, AuthorSummary author, ContentStatus status,
                                  Instant createdAt, Instant updatedAt) {

        public static CommentResponse from(ForumComment c) {
            return new CommentResponse(c.getId(), c.getPost().getId(), c.getContent(),
                    AuthorSummary.from(c.getAuthor()), c.getStatus(), c.getCreatedAt(), c.getUpdatedAt());
        }
    }

    public record LikeResponse(boolean liked, int likeCount) {
    }

    public record ReportResponse(Long id, Report.TargetType targetType, Long targetId, String reason,
                                 Report.Status status, Instant createdAt) {

        public static ReportResponse from(Report r) {
            return new ReportResponse(r.getId(), r.getTargetType(), r.getTargetId(), r.getReason(), r.getStatus(),
                    r.getCreatedAt());
        }
    }

    public static String excerptOf(String content) {
        if (content == null || content.length() <= EXCERPT_LENGTH) {
            return content;
        }
        return content.substring(0, EXCERPT_LENGTH - 3) + "...";
    }
}
