package com.moaft.domain.material.dto;

import com.moaft.domain.material.enums.MaterialType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import javax.annotation.Nullable;
import java.time.LocalDateTime;

public class MediaAssetDto {

    public record IssueUploadUrlRequestDto(
            @Schema(description = "원본 파일명", example = "video.mp4")
            @NotBlank @Size(max = 255) String originalFileName,

            @Schema(description = "파일 크기(바이트). 50MB 미만이며 실제 파일 크기와 정확히 같아야 함", example = "31457280")
            @NotNull @Positive Long fileSize,

            @Schema(description = "MIME 타입. 이미지(jpeg, png, webp, gif), 영상(mp4, quicktime, webm), 파일(pdf, docx, pptx, xlsx, zip)만 허용",
                    example = "video/mp4")
            @NotBlank String mimeType
    ) {}

    public record IssueUploadUrlResponseDto(
            @Schema(description = "파일 ID", example = "1")
            Long mediaAssetId,

            @Schema(description = "원본을 PUT으로 올릴 S3 URL", example = "https://...")
            String uploadUrl,

            @Schema(description = "썸네일을 PUT으로 올릴 S3 URL. 파일 형식과 관계없이 항상 발급하며, 썸네일이 없으면 사용하지 않음", example = "https://...")
            String thumbnailUploadUrl,

            @Schema(description = "업로드 URL 만료 일시", example = "2026-12-30T01:30:00")
            LocalDateTime expiresAt
    ) {}

    public record CompleteUploadResponseDto(
            @Schema(description = "파일 ID", example = "1")
            Long mediaAssetId,

            @Schema(description = "파일 유형 (IMAGE, VIDEO, FILE)", example = "VIDEO")
            MaterialType mediaType,

            @Schema(description = "원본 조회 URL. 1시간 뒤 만료", example = "https://...")
            String fileUrl,

            @Schema(description = "썸네일 조회 URL. 1시간 뒤 만료. 업로드된 썸네일이 없으면 null", example = "https://...")
            String thumbnailUrl // 업로드된 썸네일이 없으면 null
    ) {}
}
