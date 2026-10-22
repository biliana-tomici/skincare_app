package com.skincareai.analysis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.skincareai.ai.AiClient;
import com.skincareai.ai.AiDtos;
import com.skincareai.analysis.ImageStorageService.ImageFormat;
import com.skincareai.analysis.dto.AnalysisDtos.AnalysisResponse;
import com.skincareai.analysis.dto.AnalysisDtos.AnalysisSummary;
import com.skincareai.common.PageResponse;
import com.skincareai.common.exception.ApiException;
import com.skincareai.product.ProductService;
import com.skincareai.skin.SkinConcern;
import com.skincareai.skin.SkinType;
import com.skincareai.user.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SkinAnalysisService {

    private static final int RECOMMENDED_PRODUCTS_LIMIT = 6;

    public record StoredImage(byte[] data, String contentType) {
    }

    private final SkinAnalysisRepository analysisRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorage;
    private final AiClient aiClient;
    private final ProductService productService;

    /** Not transactional on purpose: no DB connection is held while waiting for the (slow) AI service. */
    public AnalysisResponse analyze(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("An image file is required");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        ImageFormat format = ImageStorageService.detectFormat(data)
                .orElseThrow(() -> ApiException.badRequest("Only JPEG, PNG or WEBP images are supported"));

        AiDtos.AnalysisResult result = aiClient.analyzeSkin(data, "upload." + format.extension(),
                format.contentType());
        SkinType skinType = SkinType.parse(result.skinType())
                .orElseThrow(() -> ApiException.serviceUnavailable("AI service returned an unknown skin type"));

        SkinAnalysis analysis = new SkinAnalysis();
        analysis.setUser(userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found")));
        analysis.setSkinType(skinType);
        analysis.setSkinTypeConfidence(result.skinTypeConfidence());
        analysis.setModelVersion(result.modelVersion());
        if (result.conditions() != null) {
            result.conditions().stream()
                    .flatMap(c -> SkinConcern.parse(c.name()).map(sc -> new DetectedCondition(sc, c.confidence()))
                            .stream())
                    .sorted(Comparator.comparingDouble(DetectedCondition::getConfidence).reversed())
                    .forEach(analysis.getConditions()::add);
        }
        if (result.recommendations() != null) {
            analysis.getRecommendations().addAll(result.recommendations());
        }

        String imagePath = imageStorage.store(data, format);
        analysis.setImagePath(imagePath);
        analysis.setImageContentType(format.contentType());
        try {
            analysisRepository.save(analysis);
        } catch (RuntimeException ex) {
            imageStorage.delete(imagePath);
            throw ex;
        }
        return toResponse(analysis);
    }

    @Transactional(readOnly = true)
    public PageResponse<AnalysisSummary> list(Long userId, Pageable pageable) {
        return PageResponse.of(analysisRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable),
                AnalysisSummary::from);
    }

    @Transactional(readOnly = true)
    public AnalysisResponse get(Long userId, Long analysisId) {
        return toResponse(find(userId, analysisId));
    }

    @Transactional(readOnly = true)
    public StoredImage getImage(Long userId, Long analysisId) {
        SkinAnalysis analysis = find(userId, analysisId);
        return new StoredImage(imageStorage.load(analysis.getImagePath()), analysis.getImageContentType());
    }

    @Transactional
    public void delete(Long userId, Long analysisId) {
        SkinAnalysis analysis = find(userId, analysisId);
        analysisRepository.delete(analysis);
        analysisRepository.flush();
        imageStorage.delete(analysis.getImagePath());
    }

    /** Deletes stored image files for a user that is about to be removed (DB rows cascade). */
    @Transactional(readOnly = true)
    public void deleteImagesOfUser(Long userId) {
        analysisRepository.findByUserId(userId).forEach(a -> imageStorage.delete(a.getImagePath()));
    }

    @Transactional(readOnly = true)
    public Optional<AiDtos.UserContext> latestContext(Long userId) {
        return analysisRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .map(a -> new AiDtos.UserContext(a.getSkinType().name(),
                        a.getConditions().stream().map(c -> c.getCondition().name()).toList()));
    }

    private SkinAnalysis find(Long userId, Long analysisId) {
        return analysisRepository.findByIdAndUserId(analysisId, userId)
                .orElseThrow(() -> ApiException.notFound("Analysis not found"));
    }

    private AnalysisResponse toResponse(SkinAnalysis analysis) {
        List<SkinConcern> concerns = analysis.getConditions().stream().map(DetectedCondition::getCondition).toList();
        return AnalysisResponse.from(analysis,
                productService.recommendFor(analysis.getSkinType(), concerns, RECOMMENDED_PRODUCTS_LIMIT));
    }
}
