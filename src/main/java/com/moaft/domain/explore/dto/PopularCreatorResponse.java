package com.moaft.domain.explore.dto;

public record PopularCreatorResponse(
        Long userId,
        String nickname,
        String profileImageUrl,
        long totalSavedCount
) {
}
