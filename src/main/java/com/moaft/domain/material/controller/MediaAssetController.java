package com.moaft.domain.material.controller;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.service.MediaAssetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RequestMapping("/media-assets")
@RestController
public class MediaAssetController {
    private final MediaAssetService mediaAssetService;

    @PostMapping("/presigned-urls")
    public ResponseEntity<MediaAssetDto.IssueUploadUrlResponseDto> issueUploadUrl(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody MediaAssetDto.IssueUploadUrlRequestDto request
    ) {
        MediaAssetDto.IssueUploadUrlResponseDto response = mediaAssetService.issueUploadUrl(userId, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{mediaAssetId}/complete")
    public ResponseEntity<MediaAssetDto.CompleteUploadResponseDto> completeUpload(
            @AuthenticationPrincipal Long userId,
            @PathVariable Long mediaAssetId
    ) {
        return ResponseEntity.ok(mediaAssetService.completeUpload(userId, mediaAssetId));
    }
}
