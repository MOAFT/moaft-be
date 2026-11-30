package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.entity.AiAnalysisJob;
import com.moaft.domain.ai.entity.AnalysisJobStatus;
import com.moaft.domain.ai.entity.AnalysisType;
import com.moaft.domain.ai.repository.AiAnalysisJobRepository;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.user.entity.User;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class AiAnalysisJobService {

    private final AiAnalysisJobRepository repository;
    private final ApplicationEventPublisher events;
    private final ObjectMapper objectMapper;

    public AiAnalysisJobService(AiAnalysisJobRepository repository, ApplicationEventPublisher events,
                                ObjectMapper objectMapper) {
        this.repository = repository;
        this.events = events;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public JobStatus createJob(User user, Record record, AiAnalysisDto.Request request) {
        if (user == null || user.getId() == null || request == null || request.recordType() == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (record != null && !Objects.equals(record.getUser().getId(), user.getId())) {
            throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
        }
        if (record != null && !record.getRecordType().name().equals(request.recordType().name())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        AnalysisType analysisType = AnalysisType.valueOf(request.recordType().name());
        String requestJson = objectMapper.writeValueAsString(request);
        AiAnalysisJob job = repository.save(
                AiAnalysisJob.pending(user, record, analysisType, LocalDateTime.now().withNano(0)));
        events.publishEvent(new JobCreated(job.getId(), requestJson));
        return JobStatus.from(job);
    }

    @Transactional(readOnly = true)
    public JobStatus getStatus(Long analysisId, Long userId) {
        return JobStatus.from(findOwnedJob(analysisId, userId));
    }

    @Transactional(readOnly = true)
    public JsonNode getResult(Long analysisId, Long userId) {
        AiAnalysisJob job = findOwnedJob(analysisId, userId);
        if (job.getStatus() != AnalysisJobStatus.DONE || job.getResultData() == null) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_RESULT_UNAVAILABLE);
        }
        return objectMapper.readTree(job.getResultData());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean startJob(Long analysisId) {
        return repository.findByIdForUpdate(analysisId).map(AiAnalysisJob::start).orElse(false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeJob(Long analysisId, String resultJson) {
        repository.findByIdForUpdate(analysisId)
                .ifPresent(job -> job.complete(resultJson, LocalDateTime.now().withNano(0)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failJob(Long analysisId) {
        repository.findByIdForUpdate(analysisId)
                .ifPresent(job -> job.fail(ErrorCode.AI_ANALYSIS_FAILED.getMessage(), LocalDateTime.now().withNano(0)));
    }

    private AiAnalysisJob findOwnedJob(Long analysisId, Long userId) {
        AiAnalysisJob job = repository.findById(analysisId)
                .orElseThrow(() -> new BusinessException(ErrorCode.AI_ANALYSIS_JOB_NOT_FOUND));
        if (!Objects.equals(job.getUser().getId(), userId)) {
            throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
        }
        return job;
    }

    record JobCreated(Long analysisId, String requestJson) {
    }

    public record JobStatus(Long analysisId, Long recordId, AnalysisJobStatus status, LocalDateTime requestedAt,
                            LocalDateTime completedAt, String errorMessage) {

        private static JobStatus from(AiAnalysisJob job) {
            Record record = job.getRecord();
            return new JobStatus(job.getId(), record == null ? null : record.getId(), job.getStatus(),
                    job.getRequestedAt(), job.getCompletedAt(), job.getErrorMessage());
        }
    }
}
