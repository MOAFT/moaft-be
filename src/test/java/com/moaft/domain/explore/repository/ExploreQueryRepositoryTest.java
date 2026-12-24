package com.moaft.domain.explore.repository;

import com.moaft.domain.explore.ExploreDatabaseTest;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSortType;
import com.moaft.domain.record.entity.ResultType;
import com.moaft.global.config.QueryDslConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ExploreDatabaseTest
@Import({QueryDslConfig.class, ExploreQueryRepository.class})
class ExploreQueryRepositoryTest {

    @Autowired
    ExploreQueryRepository repository;

    @Test
    void pagesOnlyPublicPublishedRecordsWithoutDuplicatingMatches() {
        var first = repository.searchPublicRecords(new PublicRecordSearchRequest("탐색", null, null, null, 0, 1));
        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getContent()).extracting(PublicRecordRow::recordId).containsExactly(252L);
        var second = repository.searchPublicRecords(new PublicRecordSearchRequest("탐색", null, null, null, 1, 1));
        assertThat(second.getContent()).extracting(PublicRecordRow::recordId).containsExactly(251L);
    }

    @Test
    void filtersByToolAndReturnsAllTagsAndExactSaveCount() {
        var request = new PublicRecordSearchRequest(" EXPLOREtool ", List.of(ResultType.IMAGE, ResultType.TEXT),
                List.of(251L, 252L), RecordSortType.MOST_SAVED, 0, 12);
        var page = repository.searchPublicRecords(request);
        assertThat(page.getContent()).singleElement().satisfies(row -> {
            assertThat(row.savedCount()).isEqualTo(2);
            assertThat(row.tags()).containsExactly("스케치", "스케치북");
            assertThat(row.thumbnailKey()).isEqualTo("images/card.png");
            assertThat(row.categoryName()).isEqualTo("디자인");
            assertThat(row.nickname()).isEqualTo("maker");
        });
    }

    @Test
    void findsRecordOnceWhenMultipleVariationItemsUseTheSameTool() {
        var request = new PublicRecordSearchRequest(" variationTOOL ", null, null, null, 0, 1);
        var page = repository.searchPublicRecords(request);

        assertThat(page.getTotalElements()).isOne();
        assertThat(page.getContent()).extracting(PublicRecordRow::recordId).containsExactly(252L);
    }

    @Test
    void combinesTagSearchWithResultFilter() {
        assertThat(repository.searchPublicRecords(new PublicRecordSearchRequest(
                "스케치", null, null, null, null, null)).getTotalElements()).isOne();
        assertThat(repository.searchPublicRecords(new PublicRecordSearchRequest(
                "스케치", List.of(ResultType.VIDEO), null, null, null, null)).getContent()).isEmpty();
    }

    @Test
    void addsSavesToViewsForPopularity() {
        var page = repository.searchPublicRecords(new PublicRecordSearchRequest(
                "탐색", null, null, RecordSortType.POPULAR, null, null));
        assertThat(page.getContent()).extracting(PublicRecordRow::recordId).containsExactly(255L, 251L, 252L);
    }
}
