package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class AiAnalysisService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper;
    private final PromptTemplate productionPrompt;
    private final PromptTemplate variationPrompt;

    public AiAnalysisService(
            ChatClient.Builder chatClientBuilder,
            ObjectMapper objectMapper
    ) {
        this.chatClient = chatClientBuilder.build();
        this.objectMapper = objectMapper;

        this.productionPrompt = new PromptTemplate(
                new ClassPathResource("prompts/production-analysis.st")
        );

        this.variationPrompt = new PromptTemplate(
                new ClassPathResource("prompts/variation-analysis.st")
        );
    }

    public AiAnalysisDto.ProductionResult analyzeProduction(
            AiAnalysisDto.Request request
    ) {
        validateRequest(request, RecordType.PRODUCTION);

        String prompt = productionPrompt.render(
                Map.of("analysis_input", toJson(request))
        );

        AiAnalysisDto.ProductionResult result = requestAnalysis(prompt, AiAnalysisDto.ProductionResult.class);
        validateSearchMetadata(result.hashTags(), result.specificCategory());
        return result;
    }

    public AiAnalysisDto.VariationResult analyzeVariation(
            AiAnalysisDto.Request request
    ) {
        validateRequest(request, RecordType.VARIATION);

        String prompt = variationPrompt.render(
                Map.of("analysis_input", toJson(request))
        );

        AiAnalysisDto.VariationResult result = requestAnalysis(prompt, AiAnalysisDto.VariationResult.class);
        validateSearchMetadata(result.hashTags(), result.specificCategory());
        return result;
    }

    private <T extends AiAnalysisDto.AnalysisResult> T requestAnalysis(String prompt, Class<T> resultType) {
        T result;
        try {
            result = chatClient.prompt().user(prompt).call().entity(resultType);
        } catch (RuntimeException e) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_FAILED, e);
        }

        if (result == null) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_FAILED);
        }
        return result;
    }

    private void validateSearchMetadata(List<String> hashTags, String specificCategory) {
        if (specificCategory == null || specificCategory.isBlank()
                || hashTags == null || hashTags.size() != 5
                || hashTags.stream().anyMatch(tag -> tag == null || tag.isBlank() || tag.contains("#"))
                || hashTags.stream().map(tag -> tag.strip().toLowerCase(Locale.ROOT)).distinct().count() != 5) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_FAILED);
        }
    }

    private void validateRequest(
            AiAnalysisDto.Request request,
            RecordType expectedType
    ) {
        if (request == null || request.recordType() != expectedType) {
            throw new IllegalArgumentException(
                    "올바르지 않은 AI 분석 요청 유형입니다."
            );
        }
    }

    private String toJson(AiAnalysisDto.Request request) {
        try {
            return objectMapper.writeValueAsString(request);
        } catch (JacksonException e) {
            throw new IllegalArgumentException(
                    "AI 분석 입력 데이터를 JSON으로 변환하지 못했습니다.", e
            );
        }
    }
}
