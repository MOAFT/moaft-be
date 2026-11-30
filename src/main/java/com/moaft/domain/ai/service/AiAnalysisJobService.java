package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.entity.AiAnalysisJob;
import com.moaft.domain.ai.entity.AnalysisJobStatus;
import com.moaft.domain.ai.entity.AnalysisType;
import com.moaft.domain.ai.repository.AiAnalysisJobRepository;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.entity.RecordStatus;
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
import java.util.EnumSet;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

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
                AiAnalysisJob.pending(user, record, analysisType, LocalDateTime.now().withNano(0), requestJson));
        publishAttempt(job);
        return JobStatus.from(job);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    JobStatus retryJob(Long analysisId, Long userId, Function<Record, AiAnalysisDto.Request> rebuildRequest) {
        AiAnalysisJob job = requireOwner(repository.findByIdForUpdate(analysisId), userId);
        if (job.getStatus() != AnalysisJobStatus.FAILED) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE);
        }
        Record record = job.getRecord();
        if (record != null) {
            if (record.getStatus() != RecordStatus.DRAFT) {
                throw new BusinessException(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE);
            }
            requireNoActiveJob(record.getId());
        }

        String requestJson = job.getRequestData();
        if (requestJson == null) {
            // The previous schema kept only the result, so older jobs must use the saved draft.
            if (record == null || !record.getRecordType().name().equals(job.getAnalysisType().name())) {
                throw new BusinessException(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE);
            }
            requestJson = objectMapper.writeValueAsString(rebuildRequest.apply(record));
        }
        job.retry(requestJson);
        publishAttempt(job);
        return JobStatus.from(job);
    }

    void requireNoActiveJob(Long recordId) {
        if (repository.existsByRecord_IdAndStatusIn(recordId,
                EnumSet.of(AnalysisJobStatus.PENDING, AnalysisJobStatus.RUNNING))) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_ALREADY_RUNNING);
        }
    }

    @Transactional(readOnly = true)
    public JobStatus getStatus(Long analysisId, Long userId) {
        return JobStatus.from(requireOwner(repository.findById(analysisId), userId));
    }

    @Transactional(readOnly = true)
    public JsonNode getResult(Long analysisId, Long userId) {
        AiAnalysisJob job = requireOwner(repository.findById(analysisId), userId);
        if (job.getStatus() != AnalysisJobStatus.DONE || job.getResultData() == null) {
            throw new BusinessException(ErrorCode.AI_ANALYSIS_RESULT_UNAVAILABLE);
        }
        return objectMapper.readTree(job.getResultData());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean startJob(Long analysisId, int attemptCount) {
        return findAttemptForUpdate(analysisId, attemptCount).map(AiAnalysisJob::start).orElse(false);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void completeJob(Long analysisId, int attemptCount, String resultJson) {
        findAttemptForUpdate(analysisId, attemptCount)
                .ifPresent(job -> job.complete(resultJson, LocalDateTime.now().withNano(0)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failJob(Long analysisId, int attemptCount) {
        findAttemptForUpdate(analysisId, attemptCount)
                .ifPresent(job -> job.fail(ErrorCode.AI_ANALYSIS_FAILED.getMessage(), LocalDateTime.now().withNano(0)));
    }

    private Optional<AiAnalysisJob> findAttemptForUpdate(Long analysisId, int attemptCount) {
        return repository.findByIdForUpdate(analysisId).filter(job -> job.getAttemptCount() == attemptCount);
    }

    private void publishAttempt(AiAnalysisJob job) {
        events.publishEvent(new JobCreated(job.getId(), job.getRequestData(), job.getAttemptCount()));
    }

    private AiAnalysisJob requireOwner(Optional<AiAnalysisJob> savedJob, Long userId) {
        AiAnalysisJob job = savedJob.orElseThrow(() -> new BusinessException(ErrorCode.AI_ANALYSIS_JOB_NOT_FOUND));
        if (!Objects.equals(job.getUser().getId(), userId)) {
            throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
        }
        return job;
    }

    record JobCreated(Long analysisId, String requestJson, int attemptCount) {
    }

    public record JobStatus(Long analysisId, Long recordId, AnalysisJobStatus status, int attemptCount,
                            LocalDateTime requestedAt, LocalDateTime completedAt, String errorMessage) {

        private static JobStatus from(AiAnalysisJob job) {
            Record record = job.getRecord();
            return new JobStatus(job.getId(), record == null ? null : record.getId(), job.getStatus(),
                    job.getAttemptCount(), job.getRequestedAt(), job.getCompletedAt(), job.getErrorMessage());
        }
    }
}
