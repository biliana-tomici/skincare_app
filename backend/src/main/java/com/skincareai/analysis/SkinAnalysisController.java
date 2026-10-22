package com.skincareai.analysis;

import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.skincareai.analysis.dto.AnalysisDtos.AnalysisResponse;
import com.skincareai.analysis.dto.AnalysisDtos.AnalysisSummary;
import com.skincareai.common.PageResponse;
import com.skincareai.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/analyses")
@RequiredArgsConstructor
public class SkinAnalysisController {

    private final SkinAnalysisService analysisService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AnalysisResponse analyze(@AuthenticationPrincipal UserPrincipal principal,
                                    @RequestPart("file") MultipartFile file) {
        return analysisService.analyze(principal.id(), file);
    }

    @GetMapping
    public PageResponse<AnalysisSummary> list(@AuthenticationPrincipal UserPrincipal principal,
                                              @PageableDefault(size = 10) Pageable pageable) {
        return analysisService.list(principal.id(), pageable);
    }

    @GetMapping("/{id}")
    public AnalysisResponse get(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return analysisService.get(principal.id(), id);
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        var image = analysisService.getImage(principal.id(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.noStore())
                .body(image.data());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        analysisService.delete(principal.id(), id);
    }
}
