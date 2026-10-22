package com.skincareai;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class ForumAndAdminFlowTest extends IntegrationTestBase {

    private long createPost(String token, String title) throws Exception {
        var result = mvc.perform(post("/api/forum/posts")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", title, "content", "My routine: cleanser, niacinamide, SPF."))))
                .andExpect(status().isCreated())
                .andReturn();
        return body(result).get("id").asLong();
    }

    @Test
    void postsCommentsAndLikes() throws Exception {
        String author = registerUser();
        String reader = registerUser();
        long postId = createPost(author, "Routine for oily skin");

        mvc.perform(get("/api/forum/posts/" + postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Routine for oily skin"));

        mvc.perform(post("/api/forum/posts/" + postId + "/like").header(HttpHeaders.AUTHORIZATION, bearer(reader)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true))
                .andExpect(jsonPath("$.likeCount").value(1));

        var comment = mvc.perform(post("/api/forum/posts/" + postId + "/comments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(reader))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "Thanks, very helpful!"))))
                .andExpect(status().isCreated())
                .andReturn();
        long commentId = body(comment).get("id").asLong();

        mvc.perform(get("/api/forum/posts/" + postId).header(HttpHeaders.AUTHORIZATION, bearer(reader)))
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.commentCount").value(1))
                .andExpect(jsonPath("$.likedByMe").value(true));

        mvc.perform(get("/api/forum/posts").param("q", "oily skin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(postId));

        // Only the author may edit; the reader may not delete someone else's post.
        mvc.perform(put("/api/forum/posts/" + postId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(reader))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Hacked", "content", "Hacked"))))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/forum/posts/" + postId).header(HttpHeaders.AUTHORIZATION, bearer(reader)))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/forum/posts/" + postId + "/like").header(HttpHeaders.AUTHORIZATION, bearer(reader)))
                .andExpect(jsonPath("$.liked").value(false))
                .andExpect(jsonPath("$.likeCount").value(0));

        mvc.perform(delete("/api/forum/comments/" + commentId).header(HttpHeaders.AUTHORIZATION, bearer(reader)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/forum/posts/" + postId))
                .andExpect(jsonPath("$.commentCount").value(0));

        mvc.perform(post("/api/forum/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "anon", "content", "anon"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminModeratesReportedPost() throws Exception {
        String author = registerUser();
        String reporter = registerUser();
        long postId = createPost(author, "Buy miracle cream now!!!");

        var report = mvc.perform(post("/api/forum/reports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(reporter))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetType", "POST", "targetId", postId, "reason", "Spam"))))
                .andExpect(status().isCreated())
                .andReturn();
        long reportId = body(report).get("id").asLong();

        mvc.perform(post("/api/forum/reports")
                        .header(HttpHeaders.AUTHORIZATION, bearer(reporter))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("targetType", "POST", "targetId", postId, "reason", "Spam again"))))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/admin/reports").header(HttpHeaders.AUTHORIZATION, bearer(reporter)))
                .andExpect(status().isForbidden());

        String admin = adminToken();
        mvc.perform(get("/api/admin/reports").param("status", "OPEN")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + reportId + ")].targetPreview")
                        .value("Buy miracle cream now!!!"));

        mvc.perform(patch("/api/admin/reports/" + reportId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("status", "RESOLVED", "hideContent", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.targetStatus").value("HIDDEN"));

        mvc.perform(get("/api/forum/posts/" + postId)).andExpect(status().isNotFound());
        mvc.perform(get("/api/forum/posts/" + postId).header(HttpHeaders.AUTHORIZATION, bearer(author)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));

        mvc.perform(get("/api/admin/stats").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hiddenPosts").isNumber())
                .andExpect(jsonPath("$.totalUsers").isNumber());
    }

    @Test
    void adminCanDisableAndDeleteUsers() throws Exception {
        String email = uniqueEmail();
        String userToken = registerUser(email);
        long postId = createPost(userToken, "Soon to be deleted");
        String admin = adminToken();

        var me = mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andReturn();
        long userId = body(me).get("id").asLong();

        mvc.perform(patch("/api/admin/users/" + userId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("enabled", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(get("/api/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(userToken)))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", "Password123"))))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/admin/users/" + userId).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/forum/posts/" + postId)).andExpect(status().isNotFound());
    }

    @Test
    void adminManagesProducts() throws Exception {
        String admin = adminToken();
        var created = mvc.perform(post("/api/admin/products")
                        .header(HttpHeaders.AUTHORIZATION, bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Test Serum", "brand", "TestBrand", "category", "SERUM",
                                "skinTypes", new String[] {"DRY"}, "concerns", new String[] {"WRINKLES"}))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        long productId = body(created).get("id").asLong();

        mvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.skinTypes[0]").value("DRY"));

        mvc.perform(delete("/api/admin/products/" + productId).header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isNoContent());
    }
}
