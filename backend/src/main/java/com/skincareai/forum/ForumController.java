package com.skincareai.forum;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.skincareai.common.PageResponse;
import com.skincareai.forum.dto.ForumDtos.CommentRequest;
import com.skincareai.forum.dto.ForumDtos.CommentResponse;
import com.skincareai.forum.dto.ForumDtos.LikeResponse;
import com.skincareai.forum.dto.ForumDtos.PostDetail;
import com.skincareai.forum.dto.ForumDtos.PostRequest;
import com.skincareai.forum.dto.ForumDtos.PostSummary;
import com.skincareai.forum.dto.ForumDtos.ReportRequest;
import com.skincareai.forum.dto.ForumDtos.ReportResponse;
import com.skincareai.security.UserPrincipal;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/forum")
@RequiredArgsConstructor
public class ForumController {

    private final ForumService forumService;

    @GetMapping("/posts")
    public PageResponse<PostSummary> listPosts(@AuthenticationPrincipal UserPrincipal viewer,
                                               @RequestParam(required = false) String q,
                                               @PageableDefault(size = 20, sort = "createdAt",
                                                       direction = Sort.Direction.DESC) Pageable pageable) {
        return forumService.listPosts(q, viewer, pageable);
    }

    @GetMapping("/posts/{id}")
    public PostDetail getPost(@AuthenticationPrincipal UserPrincipal viewer, @PathVariable Long id) {
        return forumService.getPost(id, viewer);
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public PostDetail createPost(@AuthenticationPrincipal UserPrincipal user, @Valid @RequestBody PostRequest request) {
        return forumService.createPost(user, request);
    }

    @PutMapping("/posts/{id}")
    public PostDetail updatePost(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                                 @Valid @RequestBody PostRequest request) {
        return forumService.updatePost(id, user, request);
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        forumService.deletePost(id, user);
    }

    @PostMapping("/posts/{id}/like")
    public LikeResponse toggleLike(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        return forumService.toggleLike(id, user);
    }

    @GetMapping("/posts/{id}/comments")
    public PageResponse<CommentResponse> listComments(@AuthenticationPrincipal UserPrincipal viewer,
                                                      @PathVariable Long id,
                                                      @PageableDefault(size = 50, sort = "createdAt",
                                                              direction = Sort.Direction.ASC) Pageable pageable) {
        return forumService.listComments(id, viewer, pageable);
    }

    @PostMapping("/posts/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                                      @Valid @RequestBody CommentRequest request) {
        return forumService.addComment(id, user, request.content());
    }

    @PutMapping("/comments/{id}")
    public CommentResponse updateComment(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id,
                                         @Valid @RequestBody CommentRequest request) {
        return forumService.updateComment(id, user, request.content());
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@AuthenticationPrincipal UserPrincipal user, @PathVariable Long id) {
        forumService.deleteComment(id, user);
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportResponse report(@AuthenticationPrincipal UserPrincipal user,
                                 @Valid @RequestBody ReportRequest request) {
        return forumService.report(user, request);
    }
}
