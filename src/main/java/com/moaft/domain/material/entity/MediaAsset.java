package com.moaft.domain.material.entity;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.enums.MaterialType;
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
    @Column(nullable = false)
    private UploadStatus uploadStatus;

    @Column(nullable = false, length = 100)
    private String mimeType;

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


    public static MediaAsset createMediaAsset(MediaAssetDto.IssueUploadUrlRequestDto requestDto, User user) {
        MediaAsset mediaAsset = new MediaAsset();
        String uuid = UUID.randomUUID().toString();
        String extension = MediaAsset.getExtension(requestDto.mimeType());
        mediaAsset.storageKey = "uploads/" + user.getId() + "/" + uuid + extension;
        mediaAsset.originalFileName = requestDto.originalFileName();
        mediaAsset.uploadStatus = UploadStatus.PENDING;
        mediaAsset.fileSize = requestDto.fileSize();
        mediaAsset.mimeType = requestDto.mimeType();
        mediaAsset.mediaType = toMediaType(requestDto.mimeType());
        mediaAsset.uploadedBy = user;
        return mediaAsset;
    }
    private static MaterialType toMediaType(String mimeType){
        return switch (mimeType.split("/")[0]){
            case "image" -> MaterialType.IMAGE;
            case "video" -> MaterialType.VIDEO;
            default -> MaterialType.FILE;
        };
    }

    public static String toThumbnailStorageKey(String storageKey, String mimeType) {
        String[] thumbnailKey = storageKey.split("/");
        thumbnailKey[0] = "thumbnails";
        thumbnailKey[2] = thumbnailKey[2].substring(0, thumbnailKey[2].lastIndexOf('.')) + getExtension(mimeType);
        return String.join("/", thumbnailKey);
    }

    private static String getExtension(String mimeType) {
        return "." + mimeType.substring(mimeType.lastIndexOf('/') + 1);
    }

    public void completeUpload(String thumbnailStorageKey) {
        this.uploadStatus = UploadStatus.UPLOADED;
        this.thumbnailStorageKey  = thumbnailStorageKey;
        this.uploadedAt = LocalDateTime.now();
    }
}
