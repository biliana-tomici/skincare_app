package com.skincareai.forum;

import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.skincareai.common.PageResponse;
import com.skincareai.common.exception.ApiException;
import com.skincareai.forum.dto.ForumDtos.CommentResponse;
import com.skincareai.forum.dto.ForumDtos.LikeResponse;
import com.skincareai.forum.dto.ForumDtos.PostDetail;
import com.skincareai.forum.dto.ForumDtos.PostRequest;
import com.skincareai.forum.dto.ForumDtos.PostSummary;
import com.skincareai.forum.dto.ForumDtos.ReportRequest;
import com.skincareai.forum.dto.ForumDtos.ReportResponse;
import com.skincareai.security.UserPrincipal;
import com.skincareai.user.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Forum operations. {@code viewer} is {@code null} for anonymous readers. Hidden content is only visible to its
 * author and to administrators.
 */
@Service
@RequiredArgsConstructor
public class ForumService {

    private static final long NO_USER = -1L;

    private final ForumPostRepository postRepository;
    private final ForumCommentRepository commentRepository;
    private final PostLikeRepository likeRepository;
    private final ReportRepository reportRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public PageResponse<PostSummary> listPosts(String search, UserPrincipal viewer, Pageable pageable) {
        String text = search == null ? "" : search.trim();
        Page<ForumPost> page = viewer != null && viewer.isAdmin()
                ? postRepository.searchAll(text, pageable)
                : postRepository.searchForViewer(text, viewerId(viewer), pageable);
        Set<Long> liked = viewer == null || page.isEmpty()
                ? Set.of()
                : likeRepository.findLikedPostIds(viewer.id(), page.map(ForumPost::getId).getContent());
        return PageResponse.of(page, p -> PostSummary.from(p, liked.contains(p.getId())));
    }

    @Transactional(readOnly = true)
    public PostDetail getPost(Long postId, UserPrincipal viewer) {
        ForumPost post = findReadablePost(postId, viewer);
        boolean liked = viewer != null && likeRepository.existsByPostIdAndUserId(postId, viewer.id());
        return PostDetail.from(post, liked);
    }

    @Transactional
    public PostDetail createPost(UserPrincipal author, PostRequest request) {
        ForumPost post = new ForumPost();
        post.setAuthor(userRepository.getReferenceById(author.id()));
        post.setTitle(request.title().trim());
        post.setContent(request.content().trim());
        return PostDetail.from(postRepository.saveAndFlush(post), false);
    }

    @Transactional
    public PostDetail updatePost(Long postId, UserPrincipal user, PostRequest request) {
        ForumPost post = findPost(postId);
        if (!post.getAuthor().getId().equals(user.id())) {
            throw ApiException.forbidden("Only the author can edit this post");
        }
        post.setTitle(request.title().trim());
        post.setContent(request.content().trim());
        postRepository.flush();
        return PostDetail.from(post, likeRepository.existsByPostIdAndUserId(postId, user.id()));
    }

    @Transactional
    public void deletePost(Long postId, UserPrincipal user) {
        ForumPost post = findPost(postId);
        requireAuthorOrAdmin(post.getAuthor().getId(), user);
        reportRepository.deleteByTarget(Report.TargetType.POST, postId);
        reportRepository.deleteCommentReportsOfPost(postId);
        postRepository.delete(post);
    }

    @Transactional
    public LikeResponse toggleLike(Long postId, UserPrincipal user) {
        ForumPost post = findReadablePost(postId, user);
        var existing = likeRepository.findByPostIdAndUserId(postId, user.id());
        boolean liked;
        if (existing.isPresent()) {
            likeRepository.delete(existing.get());
            postRepository.adjustLikeCount(postId, -1);
            liked = false;
        } else {
            likeRepository.save(new PostLike(post, userRepository.getReferenceById(user.id())));
            postRepository.adjustLikeCount(postId, 1);
            liked = true;
        }
        return new LikeResponse(liked, postRepository.findLikeCount(postId));
    }

    @Transactional(readOnly = true)
    public PageResponse<CommentResponse> listComments(Long postId, UserPrincipal viewer, Pageable pageable) {
        findReadablePost(postId, viewer);
        Page<ForumComment> page = viewer != null && viewer.isAdmin()
                ? commentRepository.findByPostId(postId, pageable)
                : commentRepository.findForViewer(postId, viewerId(viewer), pageable);
        return PageResponse.of(page, CommentResponse::from);
    }

    @Transactional
    public CommentResponse addComment(Long postId, UserPrincipal author, String content) {
        ForumPost post = findReadablePost(postId, author);
        if (post.getStatus() == ContentStatus.HIDDEN) {
            throw ApiException.badRequest("Cannot comment on a hidden post");
        }
        ForumComment comment = new ForumComment();
        comment.setPost(post);
        comment.setAuthor(userRepository.getReferenceById(author.id()));
        comment.setContent(content.trim());
        commentRepository.saveAndFlush(comment);
        postRepository.adjustCommentCount(postId, 1);
        return CommentResponse.from(comment);
    }

    @Transactional
    public CommentResponse updateComment(Long commentId, UserPrincipal user, String content) {
        ForumComment comment = findComment(commentId);
        if (!comment.getAuthor().getId().equals(user.id())) {
            throw ApiException.forbidden("Only the author can edit this comment");
        }
        comment.setContent(content.trim());
        commentRepository.flush();
        return CommentResponse.from(comment);
    }

    @Transactional
    public void deleteComment(Long commentId, UserPrincipal user) {
        ForumComment comment = findComment(commentId);
        requireAuthorOrAdmin(comment.getAuthor().getId(), user);
        if (comment.getStatus() == ContentStatus.VISIBLE) {
            postRepository.adjustCommentCount(comment.getPost().getId(), -1);
        }
        reportRepository.deleteByTarget(Report.TargetType.COMMENT, commentId);
        commentRepository.delete(comment);
    }

    @Transactional
    public ReportResponse report(UserPrincipal reporter, ReportRequest request) {
        switch (request.targetType()) {
            case POST -> findReadablePost(request.targetId(), reporter);
            case COMMENT -> {
                ForumComment comment = findComment(request.targetId());
                if (comment.getStatus() == ContentStatus.HIDDEN) {
                    throw ApiException.notFound("Comment not found");
                }
            }
        }
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetIdAndStatus(reporter.id(),
                request.targetType(), request.targetId(), Report.Status.OPEN)) {
            throw ApiException.conflict("You have already reported this content");
        }
        Report report = new Report();
        report.setReporter(userRepository.getReferenceById(reporter.id()));
        report.setTargetType(request.targetType());
        report.setTargetId(request.targetId());
        report.setReason(request.reason().trim());
        return ReportResponse.from(reportRepository.save(report));
    }

    /** Changes visibility of a post (admin moderation). */
    @Transactional
    public void setPostStatus(Long postId, ContentStatus status) {
        findPost(postId).setStatus(status);
    }

    /** Changes visibility of a comment (admin moderation), keeping the post's visible-comment counter in sync. */
    @Transactional
    public void setCommentStatus(Long commentId, ContentStatus status) {
        ForumComment comment = findComment(commentId);
        if (comment.getStatus() != status) {
            postRepository.adjustCommentCount(comment.getPost().getId(), status == ContentStatus.VISIBLE ? 1 : -1);
            comment.setStatus(status);
        }
    }

    ForumPost findPost(Long postId) {
        return postRepository.findById(postId).orElseThrow(() -> ApiException.notFound("Post not found"));
    }

    ForumComment findComment(Long commentId) {
        return commentRepository.findById(commentId).orElseThrow(() -> ApiException.notFound("Comment not found"));
    }

    private ForumPost findReadablePost(Long postId, UserPrincipal viewer) {
        ForumPost post = findPost(postId);
        if (post.getStatus() == ContentStatus.HIDDEN && (viewer == null
                || !(viewer.isAdmin() || post.getAuthor().getId().equals(viewer.id())))) {
            throw ApiException.notFound("Post not found");
        }
        return post;
    }

    private static void requireAuthorOrAdmin(Long authorId, UserPrincipal user) {
        if (!user.isAdmin() && !authorId.equals(user.id())) {
            throw ApiException.forbidden("You are not allowed to modify this content");
        }
    }

    private static Long viewerId(UserPrincipal viewer) {
        return viewer == null ? NO_USER : viewer.id();
    }
}
