package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.service.AiAnalysisService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiAnalysisController.class)
@Import(AiAnalysisService.class)
class AiAnalysisControllerTest {

    private static final String PATH = "/api/v1/ai/analysis";
    private static final String PRODUCTION_REQUEST = """
            {"record_type": "PRODUCTION", "work_summary": "캐릭터 제작"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ChatModel chatModel;

    @Test
    void returnsProductionAnalysisWithSnakeCaseFields() throws Exception {
        givenModelResponse("""
                {
                  "title": "제작 기록",
                  "hashTags": ["고양이", "일러스트", "파스텔", "캐릭터", "배경"],
                  "specificCategory": "캐릭터 일러스트",
                  "steps": [{"name": "초안 제작", "tools": ["Gemini"], "candidates": [],
                             "intermediateResults": ["고양이 스케치"]}]
                }
                """);

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {
                          "record_type": "PRODUCTION",
                          "result_type": "IMAGE",
                          "category": "이미지",
                          "work_summary": "고양이 캐릭터 제작",
                          "materials": [{"type": "TEXT", "content": "작업 대화"}]
                        }
                        """))
                .andExpect(result -> assertThat(result.getResolvedException()).isNull())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("제작 기록"))
                .andExpect(jsonPath("$.hash_tags.length()").value(5))
                .andExpect(jsonPath("$.specific_category").value("캐릭터 일러스트"))
                .andExpect(jsonPath("$.steps[0].intermediate_results[0]").value("고양이 스케치"));
        verify(chatModel).call(assertArg((Prompt prompt) ->
                assertThat(prompt.getContents()).contains("PRODUCTION", "IMAGE", "이미지", "고양이 캐릭터 제작", "작업 대화")));
    }

    @Test
    void returnsVariationAnalysisWithoutReferenceRecord() throws Exception {
        givenModelResponse("""
                {
                  "title": "변화 기록",
                  "hashTags": ["고양이", "일러스트", "파스텔", "캐릭터", "배경"],
                  "specificCategory": "캐릭터 일러스트",
                  "variations": [{"name": "배경 변경", "tool": "Gemini",
                                  "descriptionCandidates": ["배경색을 변경했습니다."],
                                  "prompt": "배경색 바꾸기", "result": "새 배경", "connections": []}]
                }
                """);

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content("""
                        {"record_type": "VARIATION", "work_summary": "배경 변경"}
                        """))
                .andExpect(result -> assertThat(result.getResolvedException()).isNull())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.variations[0].description_candidates[0]").value("배경색을 변경했습니다."));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{",
            "{\"record_type\":\"OTHER\"}",
            "{\"record_type\":\"PRODUCTION\",\"materials\":[null]}",
            "{\"record_type\":\"PRODUCTION\",\"materials\":[{\"type\":\"TEXT\",\"content\":\" \"}]}"
    })
    void rejectsInvalidInputBeforeCallingAnalysis(String body) throws Exception {
        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
        verifyNoInteractions(chatModel);
    }

    @Test
    void returnsStandardErrorWhenModelCallFails() throws Exception {
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenThrow(new TransientAiException("Gemini unavailable"));

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(PRODUCTION_REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI001"))
                .andExpect(jsonPath("$.message").value("AI 분석 결과를 가져오지 못했습니다."));
        verify(chatModel).call(any(Prompt.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not JSON",
            "{\"hashTags\":[\"a\",\"b\",\"c\",\"d\"],\"specificCategory\":\"일러스트\"}",
            "{\"hashTags\":[\"a\",\" A \",\"b\",\"c\",\"d\"],\"specificCategory\":\"일러스트\"}",
            "{\"hashTags\":[\"a\",\"b\",\"c\",\"d\",\"#e\"],\"specificCategory\":\"일러스트\"}",
            "{\"hashTags\":[\"a\",\"b\",\"c\",\"d\",\"e\"],\"specificCategory\":\" \"}"
    })
    void rejectsInvalidModelResponses(String response) throws Exception {
        givenModelResponse(response);

        mockMvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).content(PRODUCTION_REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.code").value("AI001"));
        verify(chatModel).call(any(Prompt.class));
    }

    private void givenModelResponse(String response) {
        when(chatModel.getOptions()).thenReturn(ChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class)))
                .thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(response)))));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ChatClientConfiguration {

        @Bean
        ChatClient.Builder chatClientBuilder(ChatModel chatModel) {
            return ChatClient.builder(chatModel);
        }
    }
}
