package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.ObjectMapper;

@Component
public class AiAnalysisJobWorker {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisJobWorker.class);

    private final AiAnalysisJobService jobs;
    private final AiAnalysisService analysis;
    private final TaskExecutor executor;
    private final ObjectMapper objectMapper;

    public AiAnalysisJobWorker(AiAnalysisJobService jobs, AiAnalysisService analysis,
                               @Qualifier("applicationTaskExecutor") TaskExecutor executor,
                               ObjectMapper objectMapper) {
        this.jobs = jobs;
        this.analysis = analysis;
        this.executor = executor;
        this.objectMapper = objectMapper;
    }

    @TransactionalEventListener
    public void dispatch(AiAnalysisJobService.JobCreated event) {
        try {
            executor.execute(() -> run(event));
        } catch (TaskRejectedException e) {
            markFailed(event, e);
        }
    }

    private void run(AiAnalysisJobService.JobCreated event) {
        Long analysisId = event.analysisId();
        try {
            if (!jobs.startJob(analysisId, event.attemptCount())) {
                return;
            }
            AiAnalysisDto.Request request = objectMapper.readValue(event.requestJson(), AiAnalysisDto.Request.class);
            AiAnalysisDto.AnalysisResult result = switch (request.recordType()) {
                case PRODUCTION -> analysis.analyzeProduction(request);
                case VARIATION -> analysis.analyzeVariation(request);
            };
            jobs.completeJob(analysisId, event.attemptCount(), objectMapper.writeValueAsString(result));
        } catch (RuntimeException e) {
            markFailed(event, e);
        }
    }

    private void markFailed(AiAnalysisJobService.JobCreated event, RuntimeException cause) {
        log.warn("AI analysis job {} failed ({})", event.analysisId(), cause.getClass().getSimpleName());
        try {
            jobs.failJob(event.analysisId(), event.attemptCount());
        } catch (RuntimeException e) {
            log.error("Could not persist failure for AI analysis job {}", event.analysisId(), e);
        }
    }
}
