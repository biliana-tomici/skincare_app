package com.skincareai.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

/**
 * Deterministic stand-in for the Python AI service, used when {@code app.ai.mock=true}. The same image always
 * produces the same result, which keeps local development and tests reproducible.
 */
public class MockAiClient implements AiClient {

    @Override
    public AiDtos.AnalysisResult analyzeSkin(byte[] image, String filename, String contentType) {
        int seed = Arrays.hashCode(image) & Integer.MAX_VALUE;
        SkinType[] types = SkinType.values();
        SkinType skinType = types[seed % types.length];

        List<AiDtos.DetectedCondition> conditions = new ArrayList<>();
        SkinConcern[] concerns = SkinConcern.values();
        for (int i = 0; i < concerns.length; i++) {
            double confidence = ((seed >> (i * 3)) % 100) / 100.0;
            if (confidence >= 0.4) {
                conditions.add(new AiDtos.DetectedCondition(concerns[i].name(), confidence));
            }
        }

        List<String> recommendations = new ArrayList<>(baseRoutine(skinType));
        for (AiDtos.DetectedCondition condition : conditions) {
            recommendations.add(concernTip(SkinConcern.valueOf(condition.name())));
        }
        recommendations.add("Aplică în fiecare dimineață o cremă cu SPF 30+ cu spectru larg, chiar și când e înnorat.");

        return new AiDtos.AnalysisResult(skinType.name(), 0.6 + (seed % 40) / 100.0, conditions,
                recommendations, "mock-v1");
    }

    @Override
    public String chat(List<AiDtos.ChatMessage> messages, AiDtos.UserContext userContext) {
        String question = messages.isEmpty() ? "" : messages.get(messages.size() - 1).content();
        String skinInfo = userContext != null && userContext.skinType() != null
                ? " Conform ultimei tale analize, ai tenul " + skinTypeLabel(userContext.skinType()) + "."
                : "";
        return "(asistent demo) M-ai întrebat: „" + question + "”." + skinInfo
                + " O rutină simplă înseamnă: demachiant blând, tratament țintit, cremă hidratantă și SPF zilnic."
                + " Acestea sunt informații generale, nu sfaturi medicale - pentru probleme persistente mergi la un dermatolog.";
    }

    private static String skinTypeLabel(String skinType) {
        try {
            return switch (SkinType.valueOf(skinType.toUpperCase())) {
                case NORMAL -> "normal";
                case DRY -> "uscat";
                case OILY -> "gras";
                case COMBINATION -> "mixt";
                case SENSITIVE -> "sensibil";
            };
        } catch (IllegalArgumentException e) {
            return skinType.toLowerCase();
        }
    }

    private static List<String> baseRoutine(SkinType skinType) {
        return switch (skinType) {
            case DRY -> List.of("Folosește un demachiant cremos sau un lapte care nu îndepărtează uleiurile naturale.",
                    "Hidratează de două ori pe zi cu ceramide, acid hialuronic sau unt de shea.");
            case OILY -> List.of("Curăță tenul de două ori pe zi cu un gel sau o spumă blândă.",
                    "Alege o cremă hidratantă lejeră, non-comedogenică, fără uleiuri.");
            case COMBINATION -> List.of("Folosește un gel de curățare echilibrat și o cremă lejeră pe zona T.",
                    "Aplică o cremă mai bogată doar pe zonele uscate, cum ar fi obrajii.");
            case SENSITIVE -> List.of("Preferă produse fără parfum, cu puține ingrediente, și testează-le pe o zonă mică.",
                    "Caută ingrediente calmante precum centella asiatica, pantenol sau extract de ovăz.");
            case NORMAL -> List.of("Păstrează o rutină simplă: demachiant blând, cremă lejeră și protecție solară.",
                    "Adaugă dimineața un ser antioxidant (de ex. vitamina C) pentru prevenție.");
        };
    }

    private static String concernTip(SkinConcern concern) {
        return switch (concern) {
            case ACNE -> "Pentru acnee, folosește acid salicilic (BHA) sau peroxid de benzoil și evită să storci coșurile.";
            case REDNESS -> "Pentru roșeață, încearcă acid azelaic sau niacinamidă și evită apa foarte fierbinte și exfolianții duri.";
            case HYPERPIGMENTATION -> "Pentru pete, folosește vitamina C, niacinamidă sau alpha arbutin, cu SPF strict.";
            case WRINKLES -> "Pentru riduri fine, introdu treptat un retinoid seara și folosește peptide.";
        };
    }
}
