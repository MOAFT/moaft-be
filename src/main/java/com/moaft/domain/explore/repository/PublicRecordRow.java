package com.moaft.domain.explore.repository;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.Category;
import com.moaft.domain.record.enums.RecordType;

import java.time.LocalDateTime;
import java.util.List;

// 저장소 키는 서비스에서 접근 가능한 URL로 변환한다.
public record PublicRecordRow(
        Long recordId, String title, String description, RecordType recordType, MaterialType resultType,
        Category category, String thumbnailKey,
        Long userId, String nickname, String profileImageKey,
        List<String> tags, long savedCount, LocalDateTime createdAt
) {
}
