package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.service.AiAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AiAnalysisController {

    private final AiAnalysisService analysisService;

    public AiAnalysisController(AiAnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @PostMapping("/api/v1/ai/analysis")
    public AiAnalysisDto.AnalysisResult analyze(@Valid @RequestBody AiAnalysisDto.Request request) {
        return switch (request.recordType()) {
            case PRODUCTION -> analysisService.analyzeProduction(request);
            case VARIATION -> analysisService.analyzeVariation(request);
        };
    }
}
