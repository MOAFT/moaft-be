package com.moaft.domain.material.service;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Service
public class MediaAssetService {
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    private final UserRepository userRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final S3FileStorage s3FileStorage;
    private final String thumbnailMimeType = "image/jpeg";


    @Transactional
    public MediaAssetDto.IssueUploadUrlResponseDto issueUploadUrl(Long userId, MediaAssetDto.IssueUploadUrlRequestDto request) {
        validateFileSize(request.fileSize());
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        MediaAsset asset = MediaAsset.createMediaAsset(request, user);
        mediaAssetRepository.save(asset);
        String storageKey = asset.getStorageKey();
        LocalDateTime expiresAt = LocalDateTime.now().plus(s3FileStorage.getPutExpiration());
        String uploadUrl = s3FileStorage.presignPut(storageKey, asset.getMimeType());
        String thumbnailUploadUrl = s3FileStorage.presignPut(MediaAsset.toThumbnailStorageKey(storageKey, thumbnailMimeType), thumbnailMimeType);
        return new MediaAssetDto.IssueUploadUrlResponseDto(
                asset.getId(), uploadUrl, thumbnailUploadUrl, expiresAt
        );
    }

    @Transactional
    public MediaAssetDto.CompleteUploadResponseDto completeUpload(Long userId, Long mediaAssetId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        // 1. 파일 찾기
        MediaAsset mediaAsset = mediaAssetRepository.findById(mediaAssetId).orElseThrow(
                ()->new BusinessException(ErrorCode.MEDIA_ASSET_NOT_FOUND)
        );
        // 2. 본인 파일인지 확인
        if (mediaAsset.getUploadedBy() == null || !mediaAsset.getUploadedBy().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.MEDIA_ASSET_ACCESS_DENIED);
        }
        // 3. 아직 완료되지 않은 파일만 S3 확인 후 상태 변경
        if (mediaAsset.getUploadStatus() == UploadStatus.PENDING) {
            long actualSize = s3FileStorage.findSize(mediaAsset.getStorageKey())
                    .orElseThrow(() -> new BusinessException(ErrorCode.MEDIA_ASSET_NOT_UPLOADED));
            validateFileSize(actualSize);

            String thumbnailStorageKey =
                    MediaAsset.toThumbnailStorageKey(mediaAsset.getStorageKey(), thumbnailMimeType);
            boolean hasThumbnail = s3FileStorage.exists(thumbnailStorageKey);

            mediaAsset.completeUpload(hasThumbnail ? thumbnailStorageKey : null);
        }
        // 4. 응답 만들기
        String fileUrl = s3FileStorage.presignGet(mediaAsset.getStorageKey());
        String thumbnailUrl = mediaAsset.getThumbnailStorageKey() == null
                ? null
                : s3FileStorage.presignGet(mediaAsset.getThumbnailStorageKey());

        return new MediaAssetDto.CompleteUploadResponseDto(
                mediaAsset.getId(), mediaAsset.getMediaType(), fileUrl, thumbnailUrl);
    }

    // 파일 1개는 50MB 미만만 허용
    private void validateFileSize(long fileSize) {
        if (fileSize >= MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.MEDIA_ASSET_SIZE_EXCEEDED);
        }
    }
}
