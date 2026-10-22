package com.skincareai.analysis.dto;

import java.time.Instant;
import java.util.List;

import com.skincareai.analysis.SkinAnalysis;
import com.skincareai.product.dto.ProductDtos.ProductResponse;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;

public final class AnalysisDtos {

    private AnalysisDtos() {
    }

    public record ConditionResponse(SkinConcern condition, double confidence) {
    }

    public record AnalysisSummary(Long id, SkinType skinType, double skinTypeConfidence,
                                  List<ConditionResponse> conditions, String imageUrl, Instant createdAt) {

        public static AnalysisSummary from(SkinAnalysis analysis) {
            return new AnalysisSummary(analysis.getId(), analysis.getSkinType(), analysis.getSkinTypeConfidence(),
                    conditionsOf(analysis), imageUrlOf(analysis), analysis.getCreatedAt());
        }
    }

    public record AnalysisResponse(Long id, SkinType skinType, double skinTypeConfidence,
                                   List<ConditionResponse> conditions, List<String> recommendations,
                                   List<ProductResponse> recommendedProducts, String modelVersion, String imageUrl,
                                   Instant createdAt, String disclaimer) {

        public static final String DISCLAIMER = "Această analiză este generată de un model AI și are scop strict "
                + "informativ, nu reprezintă un diagnostic medical. Pentru orice problemă a pielii consultă un medic dermatolog.";

        public static AnalysisResponse from(SkinAnalysis analysis, List<ProductResponse> products) {
            return new AnalysisResponse(analysis.getId(), analysis.getSkinType(), analysis.getSkinTypeConfidence(),
                    conditionsOf(analysis), List.copyOf(analysis.getRecommendations()), products,
                    analysis.getModelVersion(), imageUrlOf(analysis), analysis.getCreatedAt(), DISCLAIMER);
        }
    }

    private static List<ConditionResponse> conditionsOf(SkinAnalysis analysis) {
        return analysis.getConditions().stream()
                .map(c -> new ConditionResponse(c.getCondition(), c.getConfidence()))
                .toList();
    }

    private static String imageUrlOf(SkinAnalysis analysis) {
        return "/api/analyses/" + analysis.getId() + "/image";
    }
}
