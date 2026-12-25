package com.moaft.domain.explore.repository;

public record PopularCreatorRow(
        Long userId,
        String nickname,
        String profileImageKey,
        long totalSavedCount
) {
}
