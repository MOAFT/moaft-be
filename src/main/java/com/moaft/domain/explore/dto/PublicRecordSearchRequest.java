package com.moaft.domain.explore.dto;

import com.moaft.domain.material.enums.MaterialType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.BindParam;

import java.util.List;

public record PublicRecordSearchRequest(
        @Size(max = 100) String keyword,
        @BindParam("result_types") @Size(max = 5) List<@NotNull MaterialType> resultTypes,
        @BindParam("category_ids") @Size(max = 100) List<@NotNull @Positive Long> categoryIds,
        RecordSortType sort,
        @PositiveOrZero Integer page,
        @Positive @Max(100) Integer size
) {
    public PublicRecordSearchRequest {
        resultTypes = resultTypes == null ? List.of() : resultTypes;
        categoryIds = categoryIds == null ? List.of() : categoryIds;
        sort = sort == null ? RecordSortType.LATEST : sort;
        page = page == null ? 0 : page;
        size = size == null ? 12 : size;
    }
}
