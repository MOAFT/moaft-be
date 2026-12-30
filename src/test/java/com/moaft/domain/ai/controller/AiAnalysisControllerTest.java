package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.entity.AnalysisJobStatus;
import com.moaft.domain.ai.service.AiAnalysisJobService;
import com.moaft.domain.ai.service.AiAnalysisRecordSubmissionService;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AiAnalysisController.class)
class AiAnalysisControllerTest {

    private static final String SUBMIT = "/api/v1/records/101/ai-analyses";
    private static final String JOB = "/api/v1/ai-analyses/501";
    private static final LocalDateTime REQUESTED_AT = LocalDateTime.of(2026, 11, 30, 13, 0);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AiAnalysisRecordSubmissionService submissions;

    @MockitoBean
    private AiAnalysisJobService jobs;

    @Test
    void acceptsWithoutRequestBodyAndReturnsTheStatusUrl() throws Exception {
        when(submissions.submit(101L, 7L)).thenReturn(
                new AiAnalysisJobService.JobStatus(501L, 101L, AnalysisJobStatus.PENDING, 1, REQUESTED_AT, null, null));

        mockMvc.perform(post(SUBMIT).principal(() -> "7"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", JOB))
                .andExpect(jsonPath("$.analysis_id").value(501))
                .andExpect(jsonPath("$.record_id").value(101))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempt_count").value(1))
                .andExpect(jsonPath("$.created_at").isString());
    }

    @Test
    void usesSucceededAsTheHttpStatusNameForDoneJobs() throws Exception {
        when(jobs.getStatus(501L, 7L)).thenReturn(new AiAnalysisJobService.JobStatus(
                501L, 101L, AnalysisJobStatus.DONE, 2, REQUESTED_AT, REQUESTED_AT.plusSeconds(10), null));

        mockMvc.perform(get(JOB).principal(() -> "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.attempt_count").value(2))
                .andExpect(jsonPath("$.completed_at").isString());
    }

    @Test
    void acceptsRetryWithTheSameAnalysisId() throws Exception {
        when(submissions.retry(501L, 7L)).thenReturn(
                new AiAnalysisJobService.JobStatus(501L, 101L, AnalysisJobStatus.PENDING, 2, REQUESTED_AT, null, null));

        mockMvc.perform(post(JOB + "/retry").principal(() -> "7"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location", JOB))
                .andExpect(jsonPath("$.analysis_id").value(501))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attempt_count").value(2));
    }

    @Test
    void returnsConflictWhenTheJobCannotBeRetried() throws Exception {
        when(submissions.retry(501L, 7L))
                .thenThrow(new BusinessException(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE));

        mockMvc.perform(post(JOB + "/retry").principal(() -> "7"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE.getCode()));
    }

    @Test
    void returnsStoredCandidates() throws Exception {
        when(jobs.getResult(501L, 7L)).thenReturn(objectMapper.readTree("""
                {"title":"포스터","hash_tags":["책"],"specific_category":"행사 포스터","steps":[]}
                """));

        mockMvc.perform(get(JOB + "/candidates").principal(() -> "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("포스터"))
                .andExpect(jsonPath("$.steps").isArray());
    }

    @Test
    void requiresAnAuthenticatedPrincipal() throws Exception {
        mockMvc.perform(post(SUBMIT).header("X-User-Id", "7"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
        mockMvc.perform(get(JOB).principal(() -> "not-an-id"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get(JOB + "/candidates"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(JOB + "/retry"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(submissions, jobs);
    }

    @Test
    void returnsConflictWhenAnalysisIsAlreadyRunning() throws Exception {
        when(submissions.submit(101L, 7L))
                .thenThrow(new BusinessException(ErrorCode.AI_ANALYSIS_ALREADY_RUNNING));

        mockMvc.perform(post(SUBMIT).principal(() -> "7"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.AI_ANALYSIS_ALREADY_RUNNING.getCode()));
    }

    @Test
    void rejectsAnotherUsersResultRequest() throws Exception {
        when(jobs.getResult(501L, 7L))
                .thenThrow(new BusinessException(ErrorCode.RECORD_ACCESS_DENIED));

        mockMvc.perform(get(JOB + "/candidates").principal(() -> "7"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(ErrorCode.RECORD_ACCESS_DENIED.getCode()));
    }
}
