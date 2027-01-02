package com.moaft.domain.explore.dto;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.Category;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.BindParam;

import java.util.List;

public record PublicRecordSearchRequest(
        @Parameter(description = "검색어 (제목, 설명, 태그, 도구명)")
        @Size(max = 100) String keyword,
        @Parameter(name = "result_types", description = "결과물 유형")
        @BindParam("result_types") @Size(max = 5) List<@NotNull MaterialType> resultTypes,
        @Parameter(description = "카테고리")
        @Size(max = 100) List<@NotNull Category> categories,
        @Parameter(description = "정렬 기준", schema = @Schema(implementation = RecordSortType.class, defaultValue = "LATEST"))
        RecordSortType sort,
        @Parameter(description = "페이지 번호 (0부터 시작)", schema = @Schema(implementation = Integer.class, defaultValue = "0"))
        @PositiveOrZero Integer page,
        @Parameter(description = "페이지당 기록 수", schema = @Schema(implementation = Integer.class, defaultValue = "12"))
        @Positive @Max(100) Integer size
) {
    public PublicRecordSearchRequest {
        resultTypes = resultTypes == null ? List.of() : resultTypes;
        categories = categories == null ? List.of() : categories;
        sort = sort == null ? RecordSortType.LATEST : sort;
        page = page == null ? 0 : page;
        size = size == null ? 12 : size;
    }
}
