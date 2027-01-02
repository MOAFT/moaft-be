package com.moaft.domain.explore.repository;

import com.moaft.domain.record.enums.RecordType;

import java.time.LocalDateTime;

public final class HomeRecordRow {

    private HomeRecordRow() {
    }

    public record DraftRow(Long recordId, String title, RecordType recordType, LocalDateTime updatedAt) {
    }

    public record BookmarkRow(Long recordId, String title, RecordType recordType, Long userId,
                              String nickname, String profileImageKey, LocalDateTime savedAt) {
    }

    public record PopularRow(Long recordId, String title, RecordType recordType, Long userId, String nickname,
                             String profileImageKey, Integer viewCount, Long savedCount, LocalDateTime createdAt) {
    }
}
