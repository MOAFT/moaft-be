package com.moaft.domain.explore.dto;

import com.moaft.global.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PopularCreatorResponseTest {

    @Test
    void serializesCreatorPageWithNullableProfileImage() {
        var mapper = JsonMapper.builder()
                .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
                .build();
        var creators = List.of(
                new PopularCreatorResponse(12L, "creatorA", "https://example.com/profile1.jpg", 150L),
                new PopularCreatorResponse(15L, "creatorB", null, 120L));
        var response = PageResponse.from(new PageImpl<>(creators, PageRequest.of(0, 10), 2));

        assertThat(mapper.readTree(mapper.writeValueAsString(response))).isEqualTo(mapper.readTree("""
                {
                  "content": [
                    {"user_id": 12, "nickname": "creatorA",
                     "profile_image_url": "https://example.com/profile1.jpg", "total_saved_count": 150},
                    {"user_id": 15, "nickname": "creatorB",
                     "profile_image_url": null, "total_saved_count": 120}
                  ],
                  "page": 0, "size": 10, "total_elements": 2, "total_pages": 1
                }
                """));
    }
}
