package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.service.AiAnalysisJobService;
import com.moaft.domain.ai.service.AiAnalysisRecordSubmissionService;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.response.ErrorResponse;
import com.moaft.global.response.PathVariableErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@Tag(name = "AI 분석", description = "분석을 요청한 뒤 Location 헤더의 주소에서 상태를 확인하고, 성공하면 후보를 조회합니다.")
@ApiResponse(responseCode = "401", description = "인증 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "403", description = "본인의 기록 또는 분석 작업이 아님",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
public class AiAnalysisController {

    private static final String JOBS_PATH = "/api/v1/ai-analyses";

    private final AiAnalysisRecordSubmissionService submissions;
    private final AiAnalysisJobService jobs;

    public AiAnalysisController(AiAnalysisRecordSubmissionService submissions, AiAnalysisJobService jobs) {
        this.submissions = submissions;
        this.jobs = jobs;
    }

    @Operation(summary = "기록 AI 분석 요청", description = """
            본인의 임시 저장 기록에 저장된 자료로 비동기 분석을 요청합니다.
            AI 입력 자료가 필요하며, 생성 모음(VARIATION)은 참조 기록만으로도 요청할 수 있습니다.
            """)
    @ApiResponse(responseCode = "202", description = "비동기 분석 접수 성공", useReturnTypeSchema = true,
            headers = @Header(name = "Location", description = "분석 상태 조회 경로",
                    schema = @Schema(type = "string", example = "/api/v1/ai-analyses/501")))
    @ApiResponse(responseCode = "400", description = "잘못된 ID 형식 또는 유효하지 않은 분석 입력",
            content = @Content(schema = @Schema(anyOf = {PathVariableErrorResponse.class, ErrorResponse.class})))
    @ApiResponse(responseCode = "404", description = "기록을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "같은 기록의 분석이 대기 중이거나 진행 중임",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/api/v1/records/{record_id}/ai-analyses")
    public ResponseEntity<JobAccepted> submit(
            @Parameter(description = "임시 저장 기록 ID") @PathVariable("record_id") Long recordId,
            @Parameter(hidden = true) Principal principal
    ) {
        return accepted(submissions.submit(recordId, userId(principal)));
    }

    @Operation(summary = "AI 분석 재시도", description = """
            실패한 작업(FAILED)을 같은 분석 ID로 다시 실행하고 시도 횟수를 늘립니다.
            이전 요청 데이터를 재사용하며, 요청 데이터가 없으면 저장된 초안에서 다시 구성합니다.
            """)
    @ApiResponse(responseCode = "202", description = "비동기 분석 접수 성공", useReturnTypeSchema = true,
            headers = @Header(name = "Location", description = "분석 상태 조회 경로",
                    schema = @Schema(type = "string", example = "/api/v1/ai-analyses/501")))
    @ApiResponse(responseCode = "400", description = "잘못된 ID 형식 또는 유효하지 않은 분석 입력",
            content = @Content(schema = @Schema(anyOf = {PathVariableErrorResponse.class, ErrorResponse.class})))
    @ApiResponse(responseCode = "404", description = "분석 작업을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "재시도할 수 없는 작업이거나 같은 기록의 분석이 이미 진행 중임",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping(JOBS_PATH + "/{analysis_id}/retry")
    public ResponseEntity<JobAccepted> retry(
            @Parameter(description = "분석 작업 ID") @PathVariable("analysis_id") Long analysisId,
            @Parameter(hidden = true) Principal principal
    ) {
        return accepted(submissions.retry(analysisId, userId(principal)));
    }

    private static ResponseEntity<JobAccepted> accepted(AiAnalysisJobService.JobStatus job) {
        return ResponseEntity.accepted()
                .location(URI.create(JOBS_PATH + "/" + job.analysisId()))
                .body(new JobAccepted(job.analysisId(), job.recordId(), job.status().name(), job.attemptCount(),
                        asOffsetDateTime(job.requestedAt())));
    }

    @Operation(summary = "AI 분석 상태 조회", description = """
            대기(PENDING), 진행 중(RUNNING), 성공(SUCCEEDED), 실패(FAILED) 중 현재 상태를 반환합니다.
            성공하면 후보를 조회할 수 있고, 실패하면 error_message에서 원인을 확인할 수 있습니다.
            """)
    @ApiResponse(responseCode = "200", description = "분석 상태 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "분석 작업 ID가 정수 형식이 아님",
            content = @Content(schema = @Schema(implementation = PathVariableErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "분석 작업을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping(JOBS_PATH + "/{analysis_id}")
    public JobState status(
            @Parameter(description = "분석 작업 ID") @PathVariable("analysis_id") Long analysisId,
            @Parameter(hidden = true) Principal principal
    ) {
        var job = jobs.getStatus(analysisId, userId(principal));
        String status = switch (job.status()) {
            case DONE -> "SUCCEEDED";
            default -> job.status().name();
        };
        return new JobState(job.analysisId(), job.recordId(), status, job.attemptCount(), asOffsetDateTime(job.requestedAt()),
                asOffsetDateTime(job.completedAt()), job.errorMessage());
    }

    @Operation(summary = "AI 분석 후보 조회", description = """
            성공한 작업의 결과를 조회합니다. 제작 과정(PRODUCTION)은 steps에 단계별 후보를,
            생성 모음(VARIATION)은 variations에 결과별 설명 후보를 반환합니다.
            """)
    @ApiResponse(responseCode = "200", description = "기록 유형별 분석 결과",
            content = @Content(mediaType = "application/json", schema = @Schema(oneOf = {
                    AiAnalysisDto.ProductionResult.class, AiAnalysisDto.VariationResult.class
            })))
    @ApiResponse(responseCode = "400", description = "분석 작업 ID가 정수 형식이 아님",
            content = @Content(schema = @Schema(implementation = PathVariableErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "분석 작업을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "분석이 성공하지 않았거나 저장된 결과가 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping(JOBS_PATH + "/{analysis_id}/candidates")
    public JsonNode candidates(
            @Parameter(description = "분석 작업 ID") @PathVariable("analysis_id") Long analysisId,
            @Parameter(hidden = true) Principal principal
    ) {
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

    public record JobAccepted(
            Long analysisId,
            @Schema(types = {"integer", "null"}, format = "int64", description = "연결된 기록이 삭제되면 null")
            Long recordId,
            @Schema(allowableValues = "PENDING") String status,
            int attemptCount, OffsetDateTime createdAt
    ) {
    }

    public record JobState(
            Long analysisId,
            @Schema(types = {"integer", "null"}, format = "int64", description = "연결된 기록이 삭제되면 null")
            Long recordId,
            @Schema(allowableValues = {"PENDING", "RUNNING", "SUCCEEDED", "FAILED"}) String status,
            int attemptCount, OffsetDateTime createdAt,
            @Schema(types = {"string", "null"}, format = "date-time", description = "작업이 종료되기 전에는 null")
            OffsetDateTime completedAt,
            @Schema(types = {"string", "null"}, description = "실패 사유가 없으면 null")
            String errorMessage
    ) {
    }
}
