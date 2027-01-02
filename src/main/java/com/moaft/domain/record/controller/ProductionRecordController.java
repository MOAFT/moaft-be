package com.moaft.domain.record.controller;

import com.moaft.domain.record.dto.ProductionRecordDto;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.service.ProductionRecordService;
import com.moaft.global.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "제작 과정 기록", description = "제작 과정 기록 생성·임시저장")
@RestController
@RequestMapping("/records/production")
@RequiredArgsConstructor
public class ProductionRecordController {

    private final ProductionRecordService productionRecordService;

    /**
     * 기록 생성 (DRAFT)
     * - 첫 입력 화면의 [시작하기] 또는 기록이 아직 없을 때의 첫 임시저장에서 호출한다.
     * - 이후 저장은 기록 수정 API를 사용한다.
     */
    @Operation(summary = "제작 과정 기록 생성", description = """
            제작 과정 기록을 임시저장(DRAFT) 상태로 생성합니다.

            - 기록이 아직 없을 때 [시작하기] 또는 첫 화면 임시저장에서 한 번만 호출합니다.
            - 첫 화면 임시저장에서는 모든 값을 비워 둘 수 있습니다.
            - [시작하기]에 필요한 값(`result_type`, `final_result`)이 있는지는 프론트에서 확인합니다.
            - `final_result`의 `material_type`은 `result_type`과 같아야 합니다.
            - 파일은 업로드 완료 처리까지 끝난 본인 파일만 연결할 수 있습니다.
            """)
    @ApiResponse(responseCode = "201", description = "생성 성공. `Location` 헤더에 `/records/{record_id}`를 담아 반환", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "`INVALID_INPUT` 형식 오류, 자료 유형 불일치 / `MEDIA_ASSET_NOT_UPLOADED` 업로드가 완료되지 않은 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "`MEDIA_ASSET_ACCESS_DENIED` 다른 유저의 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`USER_NOT_FOUND` 존재하지 않는 유저 / `MEDIA_ASSET_NOT_FOUND` 존재하지 않는 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping
    public ResponseEntity<RecordDto.CreateResponseDto> createProductionRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ProductionRecordDto.SetUpProductionRequest request
    ) {
        return created(productionRecordService.createProductionRecord(userId, request));
    }

    /**
     * 제작과정 기록 정리하기 임시저장 (REC-P-01, REC-P-05)
     * - 기록이 이미 있을 때 기록 정리하기 화면에서 저장할 때 호출
     * - 이 화면의 값만 덮어쓰고, 내용 편집하기 화면 데이터(단계·프롬프트·태그 등)는 그대로 둔다.
     */
    @Operation(summary = "제작 과정 기록 정리하기 임시저장", description = """
            기록 정리하기 화면의 현재 값을 저장합니다.

            - 기록이 이미 있을 때(`record_id`가 있을 때) 이 화면에서 저장할 때 호출합니다. 첫 저장은 기록 생성 API를 사용합니다.
            - 이 화면의 값 전체를 보냅니다. 보내지 않은 필드는 비운 것으로 처리합니다.
            - 단계·프롬프트·태그·카테고리 등 내용 편집하기 화면 데이터는 바뀌지 않습니다.
            - 결과물 유형이 바뀌어 기존 카테고리가 맞지 않으면 카테고리를 비웁니다.
            - `final_result`의 `material_type`은 `result_type`과 같아야 합니다.
            - 파일은 업로드 완료 처리까지 끝난 본인 파일만 연결할 수 있습니다.
            """)
    @ApiResponse(responseCode = "200", description = "저장 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "`INVALID_INPUT` 형식 오류, 자료 유형 불일치, 제작 과정이 아닌 기록 / `MEDIA_ASSET_NOT_UPLOADED` 업로드가 완료되지 않은 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "`RECORD_ACCESS_DENIED` 다른 유저의 기록 / `MEDIA_ASSET_ACCESS_DENIED` 다른 유저의 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`RECORD_NOT_FOUND` 존재하지 않는 기록 / `MEDIA_ASSET_NOT_FOUND` 존재하지 않는 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PutMapping("/{recordId}/setup")
    public ResponseEntity<RecordDto.SaveResponseDto> saveProductionSetup(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long recordId,
            @Valid @RequestBody ProductionRecordDto.SaveSetupProductionRequestDto request
    ) {
        return ResponseEntity.ok(productionRecordService.saveProductionSetup(userId, recordId, request));
    }

    // 201 Created + Location: /records/{record_id}
    private ResponseEntity<RecordDto.CreateResponseDto> created(RecordDto.CreateResponseDto response) {
        return ResponseEntity
                .created(URI.create("/records/" + response.recordId()))
                .body(response);
    }
}
