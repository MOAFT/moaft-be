package com.moaft.domain.explore.dto;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.global.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecordSummaryResponseTest {
    private final JsonMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    @Test
    void serializesLastPageWithRecordSummary() {
        var summary = new RecordSummaryResponse(
                101L, "캐릭터 제작", null, RecordType.PRODUCTION, MaterialType.IMAGE,
                new RecordSummaryResponse.CategoryResponse("IMAGE_CHARACTER", "캐릭터"), null,
                new RecordSummaryResponse.AuthorResponse(12L, "userA", null),
                null, 24L, LocalDateTime.of(2026, 11, 13, 14, 0));
        var page = new PageImpl<>(List.of(summary), PageRequest.of(2, 12), 25);

        var json = mapper.readTree(mapper.writeValueAsString(PageResponse.from(page)));

        assertThat(json).isEqualTo(mapper.readTree("""
                {
                  "content": [{
                    "record_id": 101, "title": "캐릭터 제작", "description": null,
                    "record_type": "PRODUCTION", "result_type": "IMAGE",
                    "category": {"code": "IMAGE_CHARACTER", "name": "캐릭터"},
                    "thumbnail_url": null,
                    "author": {"user_id": 12, "nickname": "userA", "profile_image_url": null},
                    "tags": [], "saved_count": 24, "created_at": "2026-11-13T14:00:00"
                  }],
                  "page": 2, "size": 12, "total_elements": 25, "total_pages": 3
                }
                """));
    }

    @Test
    void preservesRequestedSizeForEmptyPage() {
        var response = PageResponse.from(Page.empty(PageRequest.of(0, 12)));

        assertThat(response).isEqualTo(new PageResponse<>(List.of(), 0, 12, 0, 0));
    }
}
