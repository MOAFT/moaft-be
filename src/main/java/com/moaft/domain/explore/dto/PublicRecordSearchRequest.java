package com.moaft.domain.explore.dto;

import com.moaft.domain.record.entity.ResultType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.web.bind.annotation.BindParam;

import java.util.List;

public record PublicRecordSearchRequest(
        String keyword,
        @BindParam("result_types") List<@NotNull ResultType> resultTypes,
        @BindParam("category_ids") List<@NotNull @Positive Long> categoryIds,
        RecordSortType sort,
        @PositiveOrZero Integer page,
        @Positive Integer size
) {
    public PublicRecordSearchRequest {
        resultTypes = resultTypes == null ? List.of() : resultTypes;
        categoryIds = categoryIds == null ? List.of() : categoryIds;
        sort = sort == null ? RecordSortType.LATEST : sort;
        page = page == null ? 0 : page;
        size = size == null ? 12 : size;
    }
}
