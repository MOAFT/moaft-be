package com.moaft.domain.explore.service;

import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PopularCreatorResponse;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSummaryResponse;
import com.moaft.domain.explore.repository.ExploreQueryRepository;
import com.moaft.domain.explore.repository.PopularCreatorRow;
import com.moaft.domain.explore.repository.PublicRecordRow;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.Category;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.global.response.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExploreServiceTest {

    private final ExploreQueryRepository repository = mock(ExploreQueryRepository.class);
    private final ExploreService service = new ExploreService(repository, "https://cdn.example.com/assets/");
    private final PublicRecordSearchRequest request = new PublicRecordSearchRequest(
            "캐릭터", null, null, null, 2, 12);
    private final PageRequest pageable = PageRequest.of(2, 12);
    private final LocalDateTime createdAt = LocalDateTime.of(2026, 11, 13, 14, 0);

    @Test
    void preservesCreatorRankingAndPageMetadataWhenMappingProfileImages() {
        var query = new PopularCreatorListRequest(1, 2);
        var rows = List.of(
                new PopularCreatorRow(15L, "creatorA", "profiles/a b.png", 150),
                new PopularCreatorRow(12L, "creatorB", null, 120));
        when(repository.findPopularCreators(query)).thenReturn(new PageImpl<>(rows, PageRequest.of(1, 2), 5));

        var expected = List.of(
                new PopularCreatorResponse(15L, "creatorA", "https://cdn.example.com/assets/profiles/a%20b.png", 150),
                new PopularCreatorResponse(12L, "creatorB", null, 120));
        assertThat(service.getPopularCreators(query)).isEqualTo(new PageResponse<>(expected, 1, 2, 5, 3));
    }

    @Test
    void returnsEmptyCreatorPage() {
        var query = new PopularCreatorListRequest(0, 10);
        when(repository.findPopularCreators(query)).thenReturn(Page.empty(PageRequest.of(0, 10)));

        assertThat(service.getPopularCreators(query)).isEqualTo(new PageResponse<>(List.of(), 0, 10, 0, 0));
    }

    @Test
    void mapsSummaryAndPreservesPageMetadata() {
        var row = new PublicRecordRow(101L, "캐릭터", "설명", RecordType.PRODUCTION, MaterialType.IMAGE,
                Category.IMAGE_UI_DESIGN, "images/a #1.png", 12L, "maker", "/profiles/me.png",
                List.of("AI"), 24, createdAt);
        when(repository.searchPublicRecords(request)).thenReturn(new PageImpl<>(List.of(row), pageable, 25));

        var expected = new RecordSummaryResponse(101L, "캐릭터", "설명", RecordType.PRODUCTION, MaterialType.IMAGE,
                new RecordSummaryResponse.CategoryResponse("IMAGE_UI_DESIGN", "UI·디자인"),
                "https://cdn.example.com/assets/images/a%20%231.png",
                new RecordSummaryResponse.AuthorResponse(12L, "maker", "https://cdn.example.com/assets/profiles/me.png"),
                List.of("AI"), 24, createdAt);
        assertThat(service.searchPublicRecords(request)).isEqualTo(new PageResponse<>(List.of(expected), 2, 12, 25, 3));
    }

    @Test
    void preservesMissingCategoryAndImages() {
        var row = new PublicRecordRow(102L, "캐릭터", null, RecordType.VARIATION, MaterialType.TEXT,
                null, null, 12L, "maker", null, List.of(), 0, createdAt);
        when(repository.searchPublicRecords(request)).thenReturn(new PageImpl<>(List.of(row), pageable, 25));

        var summary = service.searchPublicRecords(request).content().getFirst();
        assertThat(summary.category()).isNull();
        assertThat(summary.thumbnailUrl()).isNull();
        assertThat(summary.author().profileImageUrl()).isNull();
    }

    @Test
    void omitsStorageKeysWhenMediaBaseUrlIsMissing() {
        var row = new PublicRecordRow(103L, "캐릭터", null, RecordType.PRODUCTION, MaterialType.IMAGE,
                null, "image.png", 12L, "maker", "profile.png", List.of(), 0, createdAt);
        when(repository.searchPublicRecords(request)).thenReturn(new PageImpl<>(List.of(row), pageable, 25));

        var summary = new ExploreService(repository, "").searchPublicRecords(request).content().getFirst();
        assertThat(summary.thumbnailUrl()).isNull();
        assertThat(summary.author().profileImageUrl()).isNull();
    }

    @Test
    void preservesEmptyPage() {
        when(repository.searchPublicRecords(request)).thenReturn(Page.empty(pageable));
        assertThat(service.searchPublicRecords(request)).isEqualTo(new PageResponse<>(List.of(), 2, 12, 0, 0));
    }
}
