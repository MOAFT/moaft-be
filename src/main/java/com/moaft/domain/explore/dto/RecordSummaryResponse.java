package com.moaft.domain.explore.dto;


import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;

import java.time.LocalDateTime;
import java.util.List;

public record RecordSummaryResponse(
        Long recordId,
        String title,
        String description,
        RecordType recordType,
        MaterialType resultType,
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
