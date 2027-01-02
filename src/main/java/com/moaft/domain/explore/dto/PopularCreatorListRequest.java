package com.moaft.domain.explore.dto;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record PopularCreatorListRequest(
        @Parameter(description = "페이지 번호 (0부터 시작)", schema = @Schema(implementation = Integer.class, defaultValue = "0"))
        @PositiveOrZero Integer page,
        @Parameter(description = "페이지당 제작자 수", schema = @Schema(implementation = Integer.class, defaultValue = "10"))
        @Positive @Max(100) Integer size
) {
    public PopularCreatorListRequest {
        page = page == null ? 0 : page;
        size = size == null ? 10 : size;
    }
}
