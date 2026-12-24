package com.moaft.domain.explore.dto;

import com.moaft.domain.record.entity.RecordType;
import com.moaft.domain.record.entity.ResultType;

import java.time.LocalDateTime;
import java.util.List;

public record RecordSummaryResponse(
        Long recordId,
        String title,
        String description,
        RecordType recordType,
        ResultType resultType,
        CategoryResponse category,
        String thumbnailUrl,
        AuthorResponse author,
        List<String> tags,
        long savedCount,
        LocalDateTime createdAt
) {
    public RecordSummaryResponse {
        tags = tags == null ? List.of() : List.copyOf(tags);
    }

    public record CategoryResponse(Long categoryId, String name) {
    }

    public record AuthorResponse(Long userId, String nickname, String profileImageUrl) {
    }
}
