package com.moaft.domain.explore.repository;

import com.moaft.domain.explore.ExploreDatabaseTest;
import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSortType;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.Category;
import com.moaft.global.config.QueryDslConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ExploreDatabaseTest
@Import({QueryDslConfig.class, ExploreQueryRepository.class})
class ExploreQueryRepositoryTest {

    @Autowired
    ExploreQueryRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void countsOnlySavesOnPublishedPublicRecordsAcrossMultipleRecords() {
        jdbc.update("update users set profile_image_asset_id = 251 where id = 251");
        jdbc.update("""
                insert into saved_record (user_id, record_id, saved_at)
                values (252, 253, now()), (252, 254, now()), (251, null, now())
                """);

        var page = repository.findPopularCreators(new PopularCreatorListRequest(0, 1));

        assertThat(page.getTotalElements()).isOne();
        assertThat(page.getContent()).containsExactly(new PopularCreatorRow(251L, "maker", "images/card.png", 3));
    }

    @Test
    void ranksBySavesThenUserIdAcrossPages() {
        jdbc.update("""
                insert into users (id, username, nickname, social_provider, oauth_id, created_at, updated_at)
                values (253, 'exp28c', 'third', 'GOOGLE', 'exp28c', now(), now())
                """);
        jdbc.update("update record set user_id = 252 where id = 252");
        jdbc.update("update record set user_id = 253 where id = 255");
        jdbc.update("""
                insert into saved_record (user_id, record_id, saved_at)
                values (251, 252, now()), (252, 252, now()), (253, 252, now()), (253, 255, now())
                """);

        var first = repository.findPopularCreators(new PopularCreatorListRequest(0, 2));
        var second = repository.findPopularCreators(new PopularCreatorListRequest(1, 2));

        assertThat(first.getTotalElements()).isEqualTo(3);
        assertThat(first.getTotalPages()).isEqualTo(2);
        assertThat(first.getContent()).containsExactly(
                new PopularCreatorRow(252L, "reader", null, 3),
                new PopularCreatorRow(251L, "maker", null, 2));
        assertThat(second.getContent()).containsExactly(new PopularCreatorRow(253L, "third", null, 2));
    }

    @Test
    void excludesPrivateProfilesAndCreatorsWithoutSaves() {
        jdbc.update("update users set is_profile_public = false where id = 251");
        jdbc.update("update record set user_id = 252 where id = 252");

        var page = repository.findPopularCreators(new PopularCreatorListRequest(0, 10));

        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
    }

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
        var request = new PublicRecordSearchRequest(" EXPLOREtool ", List.of(MaterialType.IMAGE, MaterialType.TEXT),
                List.of(Category.IMAGE_CHARACTER, Category.IMAGE_PHOTO), RecordSortType.MOST_SAVED, 0, 12);
        var page = repository.searchPublicRecords(request);
        assertThat(page.getContent()).singleElement().satisfies(row -> {
            assertThat(row.savedCount()).isEqualTo(2);
            assertThat(row.tags()).containsExactly("스케치", "스케치북");
            assertThat(row.thumbnailKey()).isEqualTo("images/card.png");
            assertThat(row.category()).isEqualTo(Category.IMAGE_CHARACTER);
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
                "스케치", List.of(MaterialType.VIDEO), null, null, null, null)).getContent()).isEmpty();
    }

    @Test
    void addsSavesToViewsForPopularity() {
        var page = repository.searchPublicRecords(new PublicRecordSearchRequest(
                "탐색", null, null, RecordSortType.POPULAR, null, null));
        assertThat(page.getContent()).extracting(PublicRecordRow::recordId).containsExactly(255L, 251L, 252L);
    }
}
