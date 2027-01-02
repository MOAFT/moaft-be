package com.moaft.domain.user.dto;

import com.moaft.domain.user.entity.Interest;

import java.util.List;

public record CreatorProfileResponse(
        Long userId,
        String username,
        String nickname,
        String profileImageUrl,
        String bio,
        List<Interest> interests,
        List<String> externalLinks
) {
    public CreatorProfileResponse {
        interests = interests == null ? List.of() : List.copyOf(interests);
        externalLinks = externalLinks == null ? List.of() : List.copyOf(externalLinks);
    }
}
