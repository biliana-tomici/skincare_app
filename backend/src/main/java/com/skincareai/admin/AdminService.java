package com.skincareai.admin;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.skincareai.admin.dto.AdminDtos.AdminReportResponse;
import com.skincareai.admin.dto.AdminDtos.ResolveReportRequest;
import com.skincareai.admin.dto.AdminDtos.StatsResponse;
import com.skincareai.admin.dto.AdminDtos.UpdateUserRequest;
import com.skincareai.analysis.SkinAnalysisRepository;
import com.skincareai.analysis.SkinAnalysisService;
import com.skincareai.common.PageResponse;
import com.skincareai.common.exception.ApiException;
import com.skincareai.forum.ContentStatus;
import com.skincareai.forum.ForumComment;
import com.skincareai.forum.ForumCommentRepository;
import com.skincareai.forum.ForumPost;
import com.skincareai.forum.ForumPostRepository;
import com.skincareai.forum.ForumService;
import com.skincareai.forum.Report;
import com.skincareai.forum.ReportRepository;
import com.skincareai.forum.dto.ForumDtos;
import com.skincareai.forum.dto.ForumDtos.CommentResponse;
import com.skincareai.forum.dto.ForumDtos.PostSummary;
import com.skincareai.security.UserPrincipal;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.Role;
import com.skincareai.user.User;
import com.skincareai.user.UserRepository;
import com.skincareai.user.dto.AuthorSummary;
import com.skincareai.user.dto.UserResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final SkinAnalysisRepository analysisRepository;
    private final SkinAnalysisService analysisService;
    private final ForumPostRepository postRepository;
    private final ForumCommentRepository commentRepository;
    private final ReportRepository reportRepository;
    private final ForumService forumService;

    @Transactional(readOnly = true)
    public StatsResponse stats() {
        Map<SkinType, Long> bySkinType = new EnumMap<>(SkinType.class);
        analysisRepository.countBySkinType().forEach(c -> bySkinType.put(c.getSkinType(), c.getTotal()));
        Map<SkinConcern, Long> byCondition = new EnumMap<>(SkinConcern.class);
        analysisRepository.countByCondition().forEach(c -> byCondition.put(c.getCondition(), c.getTotal()));
        return new StatsResponse(
                userRepository.count(),
                userRepository.countByRole(Role.ADMIN),
                analysisRepository.count(),
                postRepository.count(),
                postRepository.countByStatus(ContentStatus.HIDDEN),
                commentRepository.count(),
                reportRepository.countByStatus(Report.Status.OPEN),
                bySkinType,
                byCondition);
    }

    // ---- users ----

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(String search, Pageable pageable) {
        return PageResponse.of(userRepository.search(search == null ? "" : search.trim(), pageable),
                UserResponse::from);
    }

    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest request, UserPrincipal admin) {
        User user = findUser(userId);
        if (user.getId().equals(admin.id())
                && (request.role() == Role.USER || Boolean.FALSE.equals(request.enabled()))) {
            throw ApiException.badRequest("You cannot demote or disable your own account");
        }
        if (request.role() != null) {
            user.setRole(request.role());
        }
        if (request.enabled() != null) {
            user.setEnabled(request.enabled());
        }
        return UserResponse.from(user);
    }

    @Transactional
    public void deleteUser(Long userId, UserPrincipal admin) {
        if (userId.equals(admin.id())) {
            throw ApiException.badRequest("You cannot delete your own account");
        }
        User user = findUser(userId);
        analysisService.deleteImagesOfUser(userId);
        userRepository.delete(user);
        userRepository.flush();
        reportRepository.deleteOrphaned();
        postRepository.recomputeCounters();
    }

    // ---- reports ----

    @Transactional(readOnly = true)
    public PageResponse<AdminReportResponse> listReports(Report.Status status, Pageable pageable) {
        Page<Report> page = status == null
                ? reportRepository.findAllWithUsers(pageable)
                : reportRepository.findByStatus(status, pageable);
        return PageResponse.of(page, this::toAdminReport);
    }

    @Transactional
    public AdminReportResponse resolveReport(Long reportId, ResolveReportRequest request, UserPrincipal admin) {
        if (request.status() == Report.Status.OPEN) {
            throw ApiException.badRequest("A report can only be RESOLVED or DISMISSED");
        }
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> ApiException.notFound("Report not found"));
        if (request.hideContent()) {
            switch (report.getTargetType()) {
                case POST -> forumService.setPostStatus(report.getTargetId(), ContentStatus.HIDDEN);
                case COMMENT -> forumService.setCommentStatus(report.getTargetId(), ContentStatus.HIDDEN);
            }
        }

        User resolver = userRepository.getReferenceById(admin.id());
        Instant now = Instant.now();
        // Closing one report closes all other open reports about the same content.
        for (Report r : reportRepository.findByTargetTypeAndTargetIdAndStatus(report.getTargetType(),
                report.getTargetId(), Report.Status.OPEN)) {
            r.setStatus(request.status());
            r.setResolvedBy(resolver);
            r.setResolvedAt(now);
        }
        report.setStatus(request.status());
        report.setResolvedBy(resolver);
        report.setResolvedAt(now);
        return toAdminReport(report);
    }

    // ---- content ----

    @Transactional(readOnly = true)
    public PageResponse<PostSummary> listPosts(String search, ContentStatus status, Pageable pageable) {
        String text = search == null ? "" : search.trim();
        Page<ForumPost> page = status == null
                ? postRepository.searchAll(text, pageable)
                : postRepository.searchByStatus(text, status, pageable);
        return PageResponse.of(page, p -> PostSummary.from(p, false));
    }

    @Transactional(readOnly = true)
    public PageResponse<CommentResponse> listComments(ContentStatus status, Pageable pageable) {
        Page<ForumComment> page = status == null
                ? commentRepository.findAllWithAuthor(pageable)
                : commentRepository.findByStatus(status, pageable);
        return PageResponse.of(page, CommentResponse::from);
    }

    private AdminReportResponse toAdminReport(Report r) {
        Long postId = null;
        String preview = null;
        ContentStatus targetStatus = null;
        AuthorSummary targetAuthor = null;
        if (r.getTargetType() == Report.TargetType.POST) {
            var post = postRepository.findById(r.getTargetId());
            if (post.isPresent()) {
                postId = post.get().getId();
                preview = post.get().getTitle();
                targetStatus = post.get().getStatus();
                targetAuthor = AuthorSummary.from(post.get().getAuthor());
            }
        } else {
            var comment = commentRepository.findById(r.getTargetId());
            if (comment.isPresent()) {
                postId = comment.get().getPost().getId();
                preview = ForumDtos.excerptOf(comment.get().getContent());
                targetStatus = comment.get().getStatus();
                targetAuthor = AuthorSummary.from(comment.get().getAuthor());
            }
        }
        return new AdminReportResponse(r.getId(), r.getTargetType(), r.getTargetId(), postId, preview, targetStatus,
                targetAuthor, r.getReason(), r.getStatus(), AuthorSummary.from(r.getReporter()),
                r.getResolvedBy() == null ? null : AuthorSummary.from(r.getResolvedBy()), r.getResolvedAt(),
                r.getCreatedAt());
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId).orElseThrow(() -> ApiException.notFound("User not found"));
    }
}
