package com.moaft.domain.explore.repository;

import com.moaft.domain.record.entity.RecordType;
import com.moaft.domain.record.entity.ResultType;

import java.time.LocalDateTime;
import java.util.List;

// 저장소 키는 서비스에서 접근 가능한 URL로 변환한다.
public record PublicRecordRow(
        Long recordId, String title, String description, RecordType recordType, ResultType resultType,
        Long categoryId, String categoryName, String thumbnailKey,
        Long userId, String nickname, String profileImageKey,
        List<String> tags, long savedCount, LocalDateTime createdAt
) {
}
