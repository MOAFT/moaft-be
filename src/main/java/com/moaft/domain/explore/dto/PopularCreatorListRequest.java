package com.moaft.domain.explore.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record PopularCreatorListRequest(
        @PositiveOrZero Integer page,
        @Positive @Max(100) Integer size
) {
    public PopularCreatorListRequest {
        page = page == null ? 0 : page;
        size = size == null ? 10 : size;
    }
}
