
package com.skincareai.ai;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.skincareai.common.exception.ApiException;

public class GeminiAiClient implements AiClient {

    private static final Logger log =
            LoggerFactory.getLogger(GeminiAiClient.class);

    private static final String ANALYSIS_PROMPT = """
            You are a skincare education assistant that analyzes
            facial skin photographs.

            Analyze only visible characteristics.
            This is not a medical diagnosis.

            Return ONLY valid JSON with this exact structure:

            {
              "skin_type": "NORMAL",
              "skin_type_confidence": 0.75,
              "conditions": [
                {
                  "name": "ACNE",
                  "confidence": 0.65
                }
              ],
              "recommendations": [
                "Use a gentle cleanser",
                "Apply moisturizer daily",
                "Use SPF 30 or higher"
              ]
            }

            RULES:

            1. skin_type must be one of:
               NORMAL, DRY, OILY, COMBINATION.

            2. Estimate skin type only from visible characteristics.
               Do not claim that sensitivity can be established
               from a photograph.

            3. conditions must contain only:
               ACNE, REDNESS, HYPERPIGMENTATION, WRINKLES.

            4. Confidence values must be between 0 and 1.
               They are estimates, not clinically calibrated probabilities.

            5. If there are no visible concerns, return an empty array.

            6. Recommendations must be written in Romanian.

            7. Do not invent medical diagnoses.

            8. If the photograph is unclear, explain its limitations
               in the recommendations and use low confidence.

            9. Return JSON only. Do not use Markdown code fences.
            """;

    private static final String CHAT_SYSTEM_PROMPT = """
            You are a helpful AI skincare assistant.

            Your role is to help users understand skincare,
            ingredients, routines and general skin care practices.

            RULES:

            1. Respond in the same language as the user.
            2. Give clear and practical explanations.
            3. Personalize answers using the user's available skin context.
            4. Never claim to diagnose a medical condition.
            5. Do not invent product ingredients or product information.
            6. For persistent, severe or concerning skin problems,
               recommend consulting a dermatologist.
            7. Explain potential irritation and the importance
               of introducing active ingredients gradually.
            8. Do not recommend using multiple strong active
               ingredients without considering compatibility.
            9. Be friendly, concise and informative.
            """;

    private final Client client;
    private final String model;
    private final ObjectMapper objectMapper;

    public GeminiAiClient(
            Client client,
            String model,
            ObjectMapper objectMapper
    ) {
        this.client = client;
        this.model = model;
        this.objectMapper = objectMapper;
    }

    @Override
    public AiDtos.AnalysisResult analyzeSkin(
            byte[] image,
            String filename,
            String contentType
    ) {
        try {
            Content content = Content.fromParts(
                    Part.fromText(ANALYSIS_PROMPT),
                    Part.fromBytes(image, contentType)
            );

            GenerateContentConfig config =
                    GenerateContentConfig.builder()
                            .responseMimeType("application/json")
                            .maxOutputTokens(1200)
                            .build();

            GenerateContentResponse response =
                    client.models.generateContent(
                            model,
                            content,
                            config
                    );

            String json = response.text();

            if (json == null || json.isBlank()) {
                throw ApiException.serviceUnavailable(
                        "Gemini returned an empty analysis"
                );
            }

            AiDtos.AnalysisResult result =
                    objectMapper.readValue(
                            json,
                            AiDtos.AnalysisResult.class
                    );

            if (result.skinType() == null
                    || result.conditions() == null
                    || result.recommendations() == null) {
                throw ApiException.serviceUnavailable(
                        "Gemini returned an incomplete analysis"
                );
            }

            return new AiDtos.AnalysisResult(
                    result.skinType(),
                    result.skinTypeConfidence(),
                    result.conditions(),
                    result.recommendations(),
                    model
            );

        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Gemini skin analysis failed", ex);

            throw ApiException.serviceUnavailable(
                    "Gemini skin analysis is currently unavailable"
            );
        }
    }

    @Override
    public String chat(
            List<AiDtos.ChatMessage> messages,
            AiDtos.UserContext userContext
    ) {
        try {
            List<Content> contents = messages.stream()
                    .map(message -> Content.builder()
                            .role(
                                    "assistant".equalsIgnoreCase(message.role())
                                            ? "model"
                                            : "user"
                            )
                            .parts(List.of(
                                    Part.fromText(message.content())
                            ))
                            .build()
                    )
                    .toList();

            String context = buildUserContext(userContext);

            Content systemInstruction = Content.fromParts(
                    Part.fromText(
                            CHAT_SYSTEM_PROMPT + "\n\n" + context
                    )
            );

            GenerateContentConfig config =
                    GenerateContentConfig.builder()
                            .systemInstruction(systemInstruction)
                            .maxOutputTokens(1200)
                            .build();

            GenerateContentResponse response =
                    client.models.generateContent(
                            model,
                            contents,
                            config
                    );

            String reply = response.text();

            if (reply == null || reply.isBlank()) {
                throw ApiException.serviceUnavailable(
                        "Gemini returned an empty reply"
                );
            }

            return reply;

        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Gemini chat request failed", ex);

            throw ApiException.serviceUnavailable(
                    "Gemini chatbot is currently unavailable"
            );
        }
    }

    private String buildUserContext(
            AiDtos.UserContext userContext
    ) {
        if (userContext == null) {
            return "No previous skin analysis is available.";
        }

        String skinType = userContext.skinType() == null
                ? "Unknown"
                : userContext.skinType();

        String concerns = userContext.concerns() == null
                ? "None available"
                : String.join(", ", userContext.concerns());

        return """
                USER SKIN CONTEXT:

                Skin type: %s
                Previously observed concerns: %s

                Use this information only as contextual guidance.
                Do not treat it as a medical diagnosis.
                """.formatted(skinType, concerns);
    }
}
