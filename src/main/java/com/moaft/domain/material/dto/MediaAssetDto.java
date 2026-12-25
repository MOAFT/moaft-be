package com.moaft.domain.material.dto;

import com.moaft.domain.material.enums.MaterialType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import javax.annotation.Nullable;
import java.time.LocalDateTime;

public class MediaAssetDto {

    public record IssueUploadUrlRequestDto(
            @NotBlank @Size(max = 255) String originalFileName,
            @NotNull @Positive Long fileSize,
            @NotBlank String mimeType
    ) {}

    public record IssueUploadUrlResponseDto(
            Long mediaAssetId,
            String uploadUrl,
            String thumbnailUploadUrl,
            LocalDateTime expiresAt
    ) {}

    public record CompleteUploadResponseDto(
            Long mediaAssetId,
            MaterialType mediaType,
            String fileUrl,
            String thumbnailUrl // 업로드된 썸네일이 없으면 null
    ) {}
}
