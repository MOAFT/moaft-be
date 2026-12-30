package com.moaft.domain.material.entity;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.material.enums.MimeType;
import com.moaft.domain.material.enums.MimeTypeConverter;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.global.exception.BusinessException;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import com.moaft.domain.user.entity.User;
import java.time.LocalDateTime;
import java.util.UUID;


@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "media_asset",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_media_asset_storage_key",
                columnNames = "storage_key")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MediaAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String storageKey;

    @Column(nullable = false, length = 255)
    private String originalFileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private UploadStatus uploadStatus;

    @Convert(converter = MimeTypeConverter.class)
    @Column(nullable = false, length = 100)
    private MimeType mimeType;

    @Column(nullable = false)
    private Long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private MaterialType mediaType;

    @Column(length = 500)
    private String thumbnailStorageKey;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploaded_by_user_id")
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private User uploadedBy;

    @Column
    private LocalDateTime uploadedAt;

    private static final MimeType DEFAULT_THUMBNAIL_MIME_TYPE = MimeType.JPEG;


    public MediaAsset(MediaAssetDto.IssueUploadUrlRequestDto requestDto, User user) {
        String uuid = UUID.randomUUID().toString();
        this.originalFileName = requestDto.originalFileName();
        this.uploadStatus = UploadStatus.PENDING;
        this.fileSize = requestDto.fileSize();
        this.mimeType = MimeType.from(requestDto.mimeType());
        this.storageKey = issueStorageKey(user.getId());
        this.mediaType = MimeType.from(requestDto.mimeType()).getMediaType();
        this.uploadedBy = user;
    }

    private String issueStorageKey(Long userId) {
        String[] key = new String[3];
        key[0] = "uploads";
        key[1] = userId + "";
        key[2] = UUID.randomUUID().toString() + this.mimeType.getExtension();
        return String.join("/", key);
    }

    // storageKey를 이용하여 썸네일 storageKey 경로 만들기
    public String toThumbnailStorageKey(String storageKey) {
        String[] thumbnailKey = storageKey.split("/");
        thumbnailKey[0] = "thumbnails";
        thumbnailKey[2] = extractUUID(storageKey) + thumbnailMimeType().getExtension();
        return String.join("/", thumbnailKey);
    }

    public String extractUUID(String key){
        String word = key.split("/")[2];
        return word.substring(0, word.lastIndexOf('.'));
    }

    public MimeType thumbnailMimeType() {
        return mediaType == MaterialType.IMAGE ? this.getMimeType() : DEFAULT_THUMBNAIL_MIME_TYPE;
    }

    public void completeUpload(Long fileSize, String thumbnailStorageKey) {
        this.fileSize = fileSize;
        this.uploadStatus = UploadStatus.UPLOADED;
        this.thumbnailStorageKey  = thumbnailStorageKey;
        this.uploadedAt = LocalDateTime.now();
    }
}
