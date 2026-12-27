package com.moaft.domain.material.enums;

import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

// 업로드를 허용하는 파일 형식. 여기에 없는 mimeType은 거절한다
@Getter
@RequiredArgsConstructor
public enum MimeType {
    // 이미지
    JPEG("image/jpeg", ".jpg", MaterialType.IMAGE),
    PNG("image/png", ".png", MaterialType.IMAGE),
    WEBP("image/webp", ".webp", MaterialType.IMAGE),
    GIF("image/gif", ".gif", MaterialType.IMAGE),

    // 영상
    MP4("video/mp4", ".mp4", MaterialType.VIDEO),
    MOV("video/quicktime", ".mov", MaterialType.VIDEO),
    WEBM("video/webm", ".webm", MaterialType.VIDEO),

    // 문서
    PDF("application/pdf", ".pdf", MaterialType.FILE),
    DOCX("application/vnd.openxmlformats-officedocument.wordprocessingml.document", ".docx", MaterialType.FILE),
    PPTX("application/vnd.openxmlformats-officedocument.presentationml.presentation", ".pptx", MaterialType.FILE),
    XLSX("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx", MaterialType.FILE),

    // 압축 파일 (Windows 브라우저는 x-zip-compressed로 보내는 경우가 많다)
    ZIP("application/zip", ".zip", MaterialType.FILE),
    ZIP_WINDOWS("application/x-zip-compressed", ".zip", MaterialType.FILE),
    ;

    private final String mimeType;
    private final String extension;
    private final MaterialType mediaType;

    public static MimeType from(String mimeType) {
        return Arrays.stream(values())
                .filter(allowed -> allowed.mimeType.equals(mimeType))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.MEDIA_ASSET_UNSUPPORTED_TYPE));
    }
}
