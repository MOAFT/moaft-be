package com.moaft.domain.material.service;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.material.enums.MimeType;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.material.repository.RecordMaterialRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Transactional(readOnly = true)
@RequiredArgsConstructor
@Service
public class MediaAssetService {
    private static final long MAX_FILE_SIZE = 50L * 1024 * 1024;

    private final UserRepository userRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final S3FileStorage s3FileStorage;
    private final RecordMaterialRepository recordMaterialRepository;

    @Transactional
    public MediaAssetDto.IssueUploadUrlResponseDto issueUploadUrl(Long userId, MediaAssetDto.IssueUploadUrlRequestDto request) {
        validateFileSize(request.fileSize());
        User user = userRepository.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        MediaAsset asset = new MediaAsset(request, user);
        mediaAssetRepository.save(asset);
        String storageKey = asset.getStorageKey();
        LocalDateTime expiresAt = LocalDateTime.now().plus(s3FileStorage.getPutExpiration());
        String uploadUrl = s3FileStorage.presignPut(storageKey, asset.getMimeType(), asset.getFileSize());
        String thumbnailUploadUrl = s3FileStorage.presignPut(asset.toThumbnailStorageKey(storageKey), asset.thumbnailMimeType(), null);
        return new MediaAssetDto.IssueUploadUrlResponseDto(
                asset.getId(), uploadUrl, thumbnailUploadUrl, expiresAt
        );
    }

    @Transactional(noRollbackFor = BusinessException.class)     //BusinessException이 발생해도 그때까지 바꾼 DB 내용은 저장
    public MediaAssetDto.CompleteUploadResponseDto completeUpload(Long userId, Long mediaAssetId) {
        // 1. 파일 찾기
        MediaAsset mediaAsset = mediaAssetRepository.findById(mediaAssetId).orElseThrow(
                ()->new BusinessException(ErrorCode.MEDIA_ASSET_NOT_FOUND)
        );
        // 2. 본인 파일인지 확인
        if (mediaAsset.getUploadedBy() == null || !mediaAsset.getUploadedBy().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.MEDIA_ASSET_ACCESS_DENIED);
        }
        // 3. 아직 완료되지 않은 파일만 S3 확인 후 상태 변경
        String storageKey = mediaAsset.getStorageKey();
        if (mediaAsset.getUploadStatus() == UploadStatus.PENDING) {
            long actualSize = s3FileStorage.findSize(storageKey)
                    .orElseThrow(() -> new BusinessException(ErrorCode.MEDIA_ASSET_NOT_UPLOADED));

            String thumbnailStorageKey = mediaAsset.toThumbnailStorageKey(storageKey);
            Optional<Long> thumbnailSize = s3FileStorage.findSize(thumbnailStorageKey);
            boolean hasThumbnail = thumbnailSize.isPresent();

            // 용량을 넘긴 파일은 S3와 DB에서 모두 지운다
            if (actualSize >= MAX_FILE_SIZE || thumbnailSize.orElse(0L) >= MAX_FILE_SIZE) {
                s3FileStorage.delete(mediaAsset.getStorageKey());   //s3에서 원본 파일 삭제
                s3FileStorage.delete(thumbnailStorageKey);  // s3에서 썸네일 삭제
                mediaAssetRepository.delete(mediaAsset);        // db에서 행 삭제
                throw new BusinessException(ErrorCode.MEDIA_ASSET_SIZE_EXCEEDED);
            }
            mediaAsset.completeUpload(actualSize, hasThumbnail ? thumbnailStorageKey : null);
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

    @Transactional
    public void deleteMediaAsset(Long userId, Long mediaAssetId) {
        // 1. 파일 찾기
        MediaAsset mediaAsset = mediaAssetRepository.findById(mediaAssetId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEDIA_ASSET_NOT_FOUND));

        // 2. 본인 파일인지 확인
        if (mediaAsset.getUploadedBy() == null || !mediaAsset.getUploadedBy().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.MEDIA_ASSET_ACCESS_DENIED);
        }
        // 3. 기록이나 프로필 이미지에 연결돼 있으면 삭제 불가
        if (recordMaterialRepository.existsByMediaAssetId(mediaAssetId)
                || userRepository.existsByProfileImageId(mediaAssetId)) {
            throw new BusinessException(ErrorCode.MEDIA_ASSET_IN_USE);
        }

        // 4. DB 삭제 후 S3의 원본과 썸네일 삭제
        String storageKey = mediaAsset.getStorageKey();
        try {
            mediaAssetRepository.delete(mediaAsset);
            mediaAssetRepository.flush();   // DELETE 쿼리를 지금 실행해서, 실패하면 S3 파일을 지우지 않는다
        } catch (DataIntegrityViolationException e) {
            // 3번 확인 직후 다른 요청이 이 파일을 기록에 연결한 경우
            throw new BusinessException(ErrorCode.MEDIA_ASSET_IN_USE, e);
        }
        s3FileStorage.delete(mediaAsset.toThumbnailStorageKey(storageKey));
        s3FileStorage.delete(storageKey);

    }
}
