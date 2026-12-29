package com.moaft.domain.material.controller;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.service.MediaAssetService;
import com.moaft.global.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "파일", description = "파일 업로드 URL 발급, 업로드 완료 처리, 삭제")
@RequiredArgsConstructor
@RequestMapping("/media-assets")
@RestController
public class MediaAssetController {
    private final MediaAssetService mediaAssetService;

    @Operation(summary = "파일 업로드 URL 발급", description = """
            S3에 파일을 직접 올릴 수 있는 URL을 발급합니다. URL은 10분 동안 유효합니다.

            **S3 업로드 방법**
            - `upload_url`로 원본을, `thumbnail_upload_url`로 썸네일을 PUT 합니다. 썸네일이 없으면 원본만 올립니다.
            - `Content-Type`: 원본은 요청한 `mime_type`과 같은 값을 보냅니다. 썸네일은 원본이 이미지면 원본과 같은 값, 아니면 `image/jpeg`입니다.
            - `If-None-Match: *` 헤더를 반드시 보냅니다.
            - `Authorization` 헤더는 보내지 않습니다.

            **S3 응답**
            - 200: 성공. 업로드 완료 처리 API를 호출합니다.
            - 403: URL이 만료됐거나 헤더·파일 크기가 발급할 때와 다릅니다. URL을 새로 발급받습니다.
            - 412: 이미 업로드된 파일입니다. 다시 올리지 않고 업로드 완료 처리 API를 호출합니다.
            """)
    @ApiResponse(responseCode = "200", description = "발급 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "`INVALID_INPUT` 필수값 누락, 형식 오류",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`USER_NOT_FOUND` 존재하지 않는 유저",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "413", description = "`MEDIA_ASSET_SIZE_EXCEEDED` 파일이 50MB 이상",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "415", description = "`MEDIA_ASSET_UNSUPPORTED_TYPE` 지원하지 않는 파일 형식",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/presigned-urls")
    public ResponseEntity<MediaAssetDto.IssueUploadUrlResponseDto> issueUploadUrl(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody MediaAssetDto.IssueUploadUrlRequestDto request
    ) {
        MediaAssetDto.IssueUploadUrlResponseDto response = mediaAssetService.issueUploadUrl(userId, request);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "파일 업로드 완료 처리", description = """
            S3에 올린 원본을 확인하고 업로드 완료 상태로 바꿉니다.

            - 원본과 썸네일의 S3 업로드가 모두 끝난 뒤 호출합니다.
            - 썸네일을 올리지 않았어도 성공하며, `thumbnail_url`은 `null`입니다.
            - 이미 완료된 파일을 다시 요청해도 200을 반환합니다.
            - 원본이나 썸네일이 50MB 이상이면 파일을 삭제하고 413을 반환합니다. URL 발급부터 다시 진행합니다.
            """)
    @ApiResponse(responseCode = "200", description = "완료 처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "`MEDIA_ASSET_NOT_UPLOADED` S3에 원본 파일이 없음",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "`MEDIA_ASSET_ACCESS_DENIED` 다른 유저의 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`MEDIA_ASSET_NOT_FOUND` 존재하지 않는 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "413", description = "`MEDIA_ASSET_SIZE_EXCEEDED` 파일이 50MB 이상",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "502", description = "`MEDIA_STORAGE_ERROR` 파일 저장소(S3) 연결 실패",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/{mediaAssetId}/complete")
    public ResponseEntity<MediaAssetDto.CompleteUploadResponseDto> completeUpload(
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "파일 ID", example = "1") @PathVariable Long mediaAssetId
    ) {
        return ResponseEntity.ok(mediaAssetService.completeUpload(userId, mediaAssetId));
    }

    @Operation(summary = "파일 삭제", description = """
            기록에 연결하지 않은 본인 파일을 삭제합니다. 원본과 썸네일이 함께 삭제됩니다.

            - 기록(임시저장 포함)이나 프로필 이미지에 연결된 파일은 삭제할 수 없습니다.
            - 기록에 연결된 파일은 기록 수정으로 먼저 연결을 해제해야 합니다.
            """)
    @ApiResponse(responseCode = "204", description = "삭제 성공")
    @ApiResponse(responseCode = "401", description = "`INVALID_TOKEN` 토큰 없음·잘못된 토큰 / `EXPIRED_TOKEN` 토큰 만료",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "403", description = "`MEDIA_ASSET_ACCESS_DENIED` 다른 유저의 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "`MEDIA_ASSET_NOT_FOUND` 존재하지 않는 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "409", description = "`MEDIA_ASSET_IN_USE` 기록이나 프로필 이미지에 연결된 파일",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "502", description = "`MEDIA_STORAGE_ERROR` 파일 저장소(S3) 연결 실패",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    @DeleteMapping("/{mediaAssetId}")
    public ResponseEntity<Void> deleteMediaAsset(
            @AuthenticationPrincipal Long userId,
            @Parameter(description = "파일 ID", example = "1") @PathVariable Long mediaAssetId
    ){
        mediaAssetService.deleteMediaAsset(userId, mediaAssetId);
        return ResponseEntity.noContent().build();
    }
}
