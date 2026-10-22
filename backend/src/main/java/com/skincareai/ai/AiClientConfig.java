package com.skincareai.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.skincareai.config.AppProperties;

@Configuration
public class AiClientConfig {

    private static final Logger log = LoggerFactory.getLogger(AiClientConfig.class);

    @Bean
    AiClient aiClient(AppProperties appProperties, RestClient.Builder restClientBuilder) {
        AppProperties.Ai ai = appProperties.ai();
        if (ai.mock()) {
            log.info("AI service is in MOCK mode (app.ai.mock=true)");
            return new MockAiClient();
        }
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(ai.connectTimeout());
        requestFactory.setReadTimeout(ai.readTimeout());
        log.info("Using AI service at {}", ai.baseUrl());
        return new HttpAiClient(restClientBuilder.baseUrl(ai.baseUrl()).requestFactory(requestFactory).build());
    }
}
