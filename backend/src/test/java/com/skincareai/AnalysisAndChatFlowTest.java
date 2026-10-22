package com.skincareai;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class AnalysisAndChatFlowTest extends IntegrationTestBase {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4, 5, 6};

    @Test
    void analyzeImageListFetchAndDelete() throws Exception {
        String token = registerUser();
        var file = new MockMultipartFile("file", "face.png", "image/png", PNG);

        var created = mvc.perform(multipart("/api/analyses").file(file)
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skinType").exists())
                .andExpect(jsonPath("$.recommendations").isNotEmpty())
                .andExpect(jsonPath("$.recommendedProducts").isArray())
                .andExpect(jsonPath("$.disclaimer").exists())
                .andReturn();
        long id = body(created).get("id").asLong();

        mvc.perform(get("/api/analyses").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(get("/api/analyses/" + id + "/image").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG));

        String otherUser = registerUser();
        mvc.perform(get("/api/analyses/" + id).header(HttpHeaders.AUTHORIZATION, bearer(otherUser)))
                .andExpect(status().isNotFound());

        mvc.perform(delete("/api/analyses/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/analyses/" + id).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void nonImageUploadIsRejected() throws Exception {
        String token = registerUser();
        var file = new MockMultipartFile("file", "notes.png", "image/png", "hello".getBytes());
        mvc.perform(multipart("/api/analyses").file(file).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void chatConversationRoundTrip() throws Exception {
        String token = registerUser();

        var created = mvc.perform(post("/api/chat/conversations")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isCreated())
                .andReturn();
        long conversationId = body(created).get("id").asLong();

        mvc.perform(post("/api/chat/conversations/" + conversationId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("content", "Which order should I apply serum and moisturizer?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userMessage.role").value("USER"))
                .andExpect(jsonPath("$.assistantMessage.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.assistantMessage.content").isNotEmpty());

        mvc.perform(get("/api/chat/conversations/" + conversationId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mvc.perform(get("/api/chat/conversations").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Which order should I apply serum and moisturizer?"));

        String otherUser = registerUser();
        mvc.perform(get("/api/chat/conversations/" + conversationId + "/messages")
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherUser)))
                .andExpect(status().isNotFound());
    }

    @Test
    void productsArePublicAndFilterable() throws Exception {
        mvc.perform(get("/api/products").param("skinType", "OILY").param("concern", "ACNE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isNotEmpty());
    }
}
