package com.moaft.domain.record.controller;

import com.moaft.domain.record.dto.ProductionRecordDto;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.dto.VariationRecordDto;
import com.moaft.domain.record.service.RecordService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "기록", description = "제작 과정·생성모음 기록 생성")
@RestController
@RequestMapping("/records")
@RequiredArgsConstructor
public class RecordController {

    private final RecordService recordService;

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
    @PostMapping("/production")
    public ResponseEntity<RecordDto.CreateResponseDto> createRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ProductionRecordDto.SetUpProductionRequest request
    ) {
        return created(recordService.createProductionRecord(userId, request));
    }

    /**
     * 생성모음 기록 생성 (REC-V-01, REC-V-02)
     * - [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]에서, 기록이 아직 없을 때 한 번 호출
     */
    @Operation(summary = "생성모음 기록 생성", description = """
            생성모음(변화 과정) 기록을 임시저장(DRAFT) 상태로 생성합니다.

            - 기록이 아직 없을 때 [시작하기] 또는 첫 화면 임시저장에서 한 번만 호출합니다.
            - 첫 화면 임시저장에서는 모든 값을 비워 둘 수 있습니다.
            - `variation_materials`는 최대 10개이며, 배열 순서가 변화 순서가 됩니다. [시작하기]에 필요한 최소 2개는 프론트에서 확인합니다.
            - `variation_materials`의 `material_type`은 모두 `result_type`과 같아야 합니다.
            - `referenced_record_ids`에는 본인이 작성한 제작 과정 기록만 넣을 수 있습니다.
            - 파일은 업로드 완료 처리까지 끝난 본인 파일만 연결할 수 있습니다.
            """)
    @ApiResponse(responseCode = "201", description = "생성 성공. `Location` 헤더에 `/records/{record_id}`를 담아 반환", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "`INVALID_INPUT` 형식 오류, 자료 유형 불일치, 제작 과정이 아닌 참조 기록 / `MEDIA_ASSET_NOT_UPLOADED` 업로드가 완료되지 않은 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "`MEDIA_ASSET_ACCESS_DENIED` 다른 유저의 파일 / `RECORD_ACCESS_DENIED` 다른 유저의 참조 기록",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`USER_NOT_FOUND` 존재하지 않는 유저 / `MEDIA_ASSET_NOT_FOUND` 존재하지 않는 파일 / `RECORD_NOT_FOUND` 존재하지 않는 참조 기록",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/variation")
    public ResponseEntity<RecordDto.CreateResponseDto> createVariationRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody VariationRecordDto.SetUpVariationRequest request
    ) {
        return created(recordService.createVariationRecord(userId, request));
    }

    // 201 Created + Location: /records/{record_id}
    private ResponseEntity<RecordDto.CreateResponseDto> created(RecordDto.CreateResponseDto response) {
        return ResponseEntity
                .created(URI.create("/records/" + response.recordId()))
                .body(response);
    }
}