package com.skincareai.ai;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.skincareai.common.exception.ApiException;

public class HttpAiClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(HttpAiClient.class);

    private final RestClient restClient;

    public HttpAiClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public AiDtos.AnalysisResult analyzeSkin(byte[] image, String filename, String contentType) {
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.parseMediaType(contentType));
        ByteArrayResource resource = new ByteArrayResource(image) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new HttpEntity<>(resource, partHeaders));

        try {
            AiDtos.AnalysisResult result = restClient.post()
                    .uri("/api/v1/analyze")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiDtos.AnalysisResult.class);
            if (result == null || result.skinType() == null) {
                throw ApiException.serviceUnavailable("AI service returned an empty analysis");
            }
            return result;
        } catch (RestClientException ex) {
            log.warn("Skin analysis request to AI service failed", ex);
            throw ApiException.serviceUnavailable("Skin analysis service is currently unavailable");
        }
    }

    @Override
    public String chat(List<AiDtos.ChatMessage> messages, AiDtos.UserContext userContext) {
        try {
            AiDtos.ChatResponse response = restClient.post()
                    .uri("/api/v1/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new AiDtos.ChatRequest(messages, userContext))
                    .retrieve()
                    .body(AiDtos.ChatResponse.class);
            if (response == null || response.reply() == null || response.reply().isBlank()) {
                throw ApiException.serviceUnavailable("AI service returned an empty reply");
            }
            return response.reply();
        } catch (RestClientException ex) {
            log.warn("Chat request to AI service failed", ex);
            throw ApiException.serviceUnavailable("Chat assistant is currently unavailable");
        }
    }
}
