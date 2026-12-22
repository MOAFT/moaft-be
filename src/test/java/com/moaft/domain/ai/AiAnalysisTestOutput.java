package com.moaft.domain.ai;

import com.moaft.domain.ai.dto.AiAnalysisDto;

import java.util.List;
import java.util.Objects;

public final class AiAnalysisTestOutput {

    private AiAnalysisTestOutput() {
    }

    public static void printProduction(AiAnalysisDto.ProductionResult result) {
        System.out.println("=== 제작 과정 기본 분석 ===");
        System.out.println("제목: " + result.title());
        System.out.println("해시태그: " + result.hashTags());
        System.out.println("세부 카테고리: " + result.specificCategory());
        System.out.println("======================");

        for (AiAnalysisDto.ProductionStep step : result.steps()) {
            System.out.println("단계: " + step.name());
            System.out.println("도구: " + step.tools());
            List<AiAnalysisDto.Candidate> candidates = Objects.requireNonNullElseGet(step.candidates(), List::of);
            for (AiAnalysisDto.Candidate candidate : candidates) {
                System.out.println("=== 후보 ===");
                List<AiAnalysisDto.ProductionDescription> descriptions =
                        Objects.requireNonNullElseGet(candidate.productionDescriptions(), List::of);
                for (AiAnalysisDto.ProductionDescription description : descriptions) {
                    System.out.println("설명: " + description.description());
                    System.out.println("프롬프트: " + description.prompts());
                }
            }
            System.out.println("중간 결과물: " + step.intermediateResults());
            System.out.println("----------------------");
        }
    }
}
