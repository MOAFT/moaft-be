package com.moaft.domain.explore.dto;

import com.moaft.domain.explore.dto.RecordSummaryResponse.AuthorResponse;
import com.moaft.domain.record.enums.RecordType;

import java.time.LocalDateTime;
import java.util.List;

public record HomeResponse(
        List<Draft> drafts,
        List<Bookmark> recentBookmarks,
        List<Popular> recentPopular
) {
    public HomeResponse {
        drafts = drafts == null ? List.of() : List.copyOf(drafts);
        recentBookmarks = recentBookmarks == null ? List.of() : List.copyOf(recentBookmarks);
        recentPopular = recentPopular == null ? List.of() : List.copyOf(recentPopular);
    }

    public record Draft(
            Long recordId,
            String title,
            RecordType recordType,
            String thumbnailUrl,
            LocalDateTime updatedAt
    ) {
    }

    public record Bookmark(
            Long recordId,
            String title,
            RecordType recordType,
            String thumbnailUrl,
            AuthorResponse author,
            LocalDateTime savedAt
    ) {
    }

    public record Popular(
            Long recordId,
            String title,
            RecordType recordType,
            String thumbnailUrl,
            AuthorResponse author,
            int viewCount,
            long savedCount,
            LocalDateTime createdAt
    ) {
    }
}
