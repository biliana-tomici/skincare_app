package com.skincareai.admin;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.skincareai.admin.dto.AdminDtos.AdminReportResponse;
import com.skincareai.admin.dto.AdminDtos.ContentStatusRequest;
import com.skincareai.admin.dto.AdminDtos.ResolveReportRequest;
import com.skincareai.admin.dto.AdminDtos.StatsResponse;
import com.skincareai.admin.dto.AdminDtos.UpdateUserRequest;
import com.skincareai.common.PageResponse;
import com.skincareai.forum.ContentStatus;
import com.skincareai.forum.ForumService;
import com.skincareai.forum.Report;
import com.skincareai.forum.dto.ForumDtos.CommentResponse;
import com.skincareai.forum.dto.ForumDtos.PostSummary;
import com.skincareai.product.ProductCategory;
import com.skincareai.product.ProductService;
import com.skincareai.product.dto.ProductDtos.ProductRequest;
import com.skincareai.product.dto.ProductDtos.ProductResponse;
import com.skincareai.security.UserPrincipal;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.dto.UserResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ForumService forumService;
    private final ProductService productService;

    @GetMapping("/stats")
    public StatsResponse stats() {
        return adminService.stats();
    }

    // ---- users ----

    @GetMapping("/users")
    public PageResponse<UserResponse> users(@RequestParam(required = false) String q,
                                            @PageableDefault(size = 20, sort = "createdAt",
                                                    direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listUsers(q, pageable);
    }

    @PatchMapping("/users/{id}")
    public UserResponse updateUser(@AuthenticationPrincipal UserPrincipal admin, @PathVariable Long id,
                                   @RequestBody UpdateUserRequest request) {
        return adminService.updateUser(id, request, admin);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@AuthenticationPrincipal UserPrincipal admin, @PathVariable Long id) {
        adminService.deleteUser(id, admin);
    }

    // ---- reports ----

    @GetMapping("/reports")
    public PageResponse<AdminReportResponse> reports(@RequestParam(required = false) Report.Status status,
                                                     @PageableDefault(size = 20, sort = "createdAt",
                                                             direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listReports(status, pageable);
    }

    @PatchMapping("/reports/{id}")
    public AdminReportResponse resolveReport(@AuthenticationPrincipal UserPrincipal admin, @PathVariable Long id,
                                             @Valid @RequestBody ResolveReportRequest request) {
        return adminService.resolveReport(id, request, admin);
    }

    // ---- forum content ----

    @GetMapping("/posts")
    public PageResponse<PostSummary> posts(@RequestParam(required = false) String q,
                                           @RequestParam(required = false) ContentStatus status,
                                           @PageableDefault(size = 20, sort = "createdAt",
                                                   direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listPosts(q, status, pageable);
    }

    @PatchMapping("/posts/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPostStatus(@PathVariable Long id, @Valid @RequestBody ContentStatusRequest request) {
        forumService.setPostStatus(id, request.status());
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(@AuthenticationPrincipal UserPrincipal admin, @PathVariable Long id) {
        forumService.deletePost(id, admin);
    }

    @GetMapping("/comments")
    public PageResponse<CommentResponse> comments(@RequestParam(required = false) ContentStatus status,
                                                  @PageableDefault(size = 20, sort = "createdAt",
                                                          direction = Sort.Direction.DESC) Pageable pageable) {
        return adminService.listComments(status, pageable);
    }

    @PatchMapping("/comments/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setCommentStatus(@PathVariable Long id, @Valid @RequestBody ContentStatusRequest request) {
        forumService.setCommentStatus(id, request.status());
    }

    @DeleteMapping("/comments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@AuthenticationPrincipal UserPrincipal admin, @PathVariable Long id) {
        forumService.deleteComment(id, admin);
    }

    // ---- products ----

    @GetMapping("/products")
    public PageResponse<ProductResponse> products(@RequestParam(required = false) SkinType skinType,
                                                  @RequestParam(required = false) SkinConcern concern,
                                                  @RequestParam(required = false) ProductCategory category,
                                                  @RequestParam(required = false) String q,
                                                  @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return productService.search(skinType, concern, category, q, true, pageable);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest request) {
        return productService.create(request);
    }

    @PutMapping("/products/{id}")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable Long id) {
        productService.delete(id);
    }
}
