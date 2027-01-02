
package com.moaft.domain.ai.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;

import java.util.List;

public class AiAnalysisDto {




    public record Request(
            RecordType recordType,
            String resultType,
            String category,
            String workSummary,
            List<Material> materials,
            String finalResult,
            ReferenceRecord referenceRecord
    ) {
    }

    public record Material(
            MaterialType type,
            String content
    ) {
    }

    public record ReferenceRecord(
            String title,
            List<ReferenceStep> steps
    ) {
    }

    public record ReferenceStep(
            String name,
            List<String> prompts,
            List<String> results
    ) {
    }

    public sealed interface AnalysisResult permits ProductionResult, VariationResult {
    }

    public record ProductionResult(
            String title,
            List<String> hashTags, // 검색용 해시태그 정확히 5개
            String specificCategory, // 세부 카테고리 (예시: 기존 카테고리가 그냥 이미지였다면 -> 브랜드 이미지)
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<ProductionStep> steps
    ) implements AnalysisResult {
    }

    public record ProductionStep(
            String name,
            List<String> tools,
            List<Candidate> candidates,
            List<String> intermediateResults
    ) {
    }

    public record Candidate(
            List<ProductionDescription> productionDescriptions
    ) {
    }

    public record ProductionDescription(
            String description,
            String prompts
    ) {
    }

    public record VariationResult(
            String title,
            List<String> hashTags, // 검색용 해시태그 정확히 5개
            String specificCategory, // 세부 카테고리 (예시: 기존 카테고리가 그냥 이미지였다면 -> 브랜드 이미지)
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            List<VariationStep> variations
    ) implements AnalysisResult {
    }

    public record VariationStep(
            String name,
            List<String> descriptionCandidates,
            List<String> tools,
            String prompt,
            String result,
            List<String> connections
    ) {
    }
}
