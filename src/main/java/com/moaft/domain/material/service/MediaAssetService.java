package com.moaft.domain.material.service;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@RequiredArgsConstructor
@Service
public class MediaAssetService {
    private final UserRepository userRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final S3FileStorage s3FileStorage;
    private final String thumbnailMimeType = "image/jpeg";


    public MediaAssetDto.IssueUploadUrlResponseDto issueUploadUrl(Long userId, MediaAssetDto.IssueUploadUrlRequestDto request) {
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
}
