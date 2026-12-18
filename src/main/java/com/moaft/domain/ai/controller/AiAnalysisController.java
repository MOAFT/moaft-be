package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.service.AiAnalysisJobService;
import com.moaft.domain.ai.service.AiAnalysisRecordSubmissionService;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

@RestController
public class AiAnalysisController {

    private static final String JOBS_PATH = "/api/v1/ai-analyses";

    private final AiAnalysisRecordSubmissionService submissions;
    private final AiAnalysisJobService jobs;

    public AiAnalysisController(AiAnalysisRecordSubmissionService submissions, AiAnalysisJobService jobs) {
        this.submissions = submissions;
        this.jobs = jobs;
    }

    @PostMapping("/api/v1/records/{record_id}/ai-analyses")
    public ResponseEntity<JobAccepted> submit(@PathVariable("record_id") Long recordId, Principal principal) {
        return accepted(submissions.submit(recordId, userId(principal)));
    }

    @PostMapping(JOBS_PATH + "/{analysis_id}/retry")
    public ResponseEntity<JobAccepted> retry(@PathVariable("analysis_id") Long analysisId, Principal principal) {
        return accepted(submissions.retry(analysisId, userId(principal)));
    }

    private static ResponseEntity<JobAccepted> accepted(AiAnalysisJobService.JobStatus job) {
        return ResponseEntity.accepted()
                .location(URI.create(JOBS_PATH + "/" + job.analysisId()))
                .body(new JobAccepted(job.analysisId(), job.recordId(), job.status().name(), job.attemptCount(),
                        asOffsetDateTime(job.requestedAt())));
    }

    @GetMapping(JOBS_PATH + "/{analysis_id}")
    public JobState status(@PathVariable("analysis_id") Long analysisId, Principal principal) {
        var job = jobs.getStatus(analysisId, userId(principal));
        String status = switch (job.status()) {
            case DONE -> "SUCCEEDED";
            default -> job.status().name();
        };
        return new JobState(job.analysisId(), job.recordId(), status, job.attemptCount(), asOffsetDateTime(job.requestedAt()),
                asOffsetDateTime(job.completedAt()), job.errorMessage());
    }

    @GetMapping(JOBS_PATH + "/{analysis_id}/candidates")
    public JsonNode candidates(@PathVariable("analysis_id") Long analysisId, Principal principal) {
        return jobs.getResult(analysisId, userId(principal));
    }

    private Long userId(Principal principal) {
        if (principal != null) {
            try {
                long id = Long.parseLong(principal.getName());
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException ignored) {
                // 인증 계층이 제공한 principal에 서비스 사용자 ID가 필요하다.
            }
        }
        throw new BusinessException(ErrorCode.INVALID_TOKEN);
    }

    private static OffsetDateTime asOffsetDateTime(LocalDateTime time) {
        return time == null ? null : time.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }

    public record JobAccepted(Long analysisId, Long recordId, String status, int attemptCount, OffsetDateTime createdAt) {
    }

    public record JobState(Long analysisId, Long recordId, String status, int attemptCount, OffsetDateTime createdAt,
                           OffsetDateTime completedAt, String errorMessage) {
    }
}
