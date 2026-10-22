package com.skincareai.ai;

import java.util.List;

public interface AiClient {

    AiDtos.AnalysisResult analyzeSkin(byte[] image, String filename, String contentType);

    String chat(List<AiDtos.ChatMessage> messages, AiDtos.UserContext userContext);
}
