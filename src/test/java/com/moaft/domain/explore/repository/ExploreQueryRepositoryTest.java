package com.moaft.domain.explore.repository;

import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSortType;
import com.moaft.domain.record.entity.ResultType;
import com.moaft.global.config.QueryDslConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/[^?]+(?:[?].*)?")
@Import({QueryDslConfig.class, ExploreQueryRepository.class})
class ExploreQueryRepositoryTest {

    @Autowired
    ExploreQueryRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("""
                insert into users (id, username, nickname, social_provider, oauth_id, created_at, updated_at)
                values (-1,'exp25a','maker','GOOGLE','exp25a',now(),now()),
                       (-2,'exp25b','other','GOOGLE','exp25b',now(),now())
                """);
        jdbc.update("insert into category (id,result_type,name) values (-1,'IMAGE','exp25cat')");
        jdbc.update("""
                insert into record (id,user_id,title,description,record_type,result_type,category_id,
                                    is_public,status,share_key,view_count,created_at,updated_at)
                values (-1,-1,'exp25 first',null,'PRODUCTION','IMAGE',-1,true,'PUBLISHED',uuid(),3,'2026-01-01',now()),
                       (-2,-1,'second','exp25 details','VARIATION','VIDEO',null,true,'PUBLISHED',uuid(),4,'2026-01-02',now()),
                       (-3,-1,'exp25 draft',null,'PRODUCTION','IMAGE',-1,true,'DRAFT',uuid(),0,now(),now()),
                       (-4,-1,'exp25 private',null,'PRODUCTION','IMAGE',-1,false,'PUBLISHED',uuid(),0,now(),now())
                """);
        jdbc.update("insert into saved_record (user_id, record_id, saved_at) values (-1,-1,now()),(-2,-1,now())");
        jdbc.update("insert into tag (id,name) values (-2,'exp25tagA'),(-1,'exp25tagB')");
        jdbc.update("insert into record_tag (record_id,tag_id) values (-1,-1),(-1,-2)");
        jdbc.update("insert into tool (id,name) values (-1,'exp25Tool')");
        jdbc.update("insert into production_step (id,record_id,step_order) values (-1,-1,1),(-2,-1,2)");
        jdbc.update("insert into production_step_tool (production_step_id,tool_id) values (-1,-1),(-2,-1)");
        jdbc.update("""
                insert into media_asset (id,storage_key,original_file_name,mime_type,file_size,media_type,created_at)
                values (-1,'exp25/image','image.png','image/png',100,'IMAGE',now())
                """);
        jdbc.update("""
                insert into record_material (record_id,media_asset_id,material_type,material_role,display_order)
                values (-1,-1,'IMAGE','FINAL_OUTPUT',0)
                """);
    }

    @Test
    void pagesOnlyPublicPublishedRecordsWithoutDuplicatingMatches() {
        var first = repository.searchPublicRecords(new PublicRecordSearchRequest("exp25", null, null, null, 0, 1));
        assertThat(first.getTotalElements()).isEqualTo(2);
        assertThat(first.getContent()).extracting(PublicRecordRow::recordId).containsExactly(-2L);
        var second = repository.searchPublicRecords(new PublicRecordSearchRequest("exp25", null, null, null, 1, 1));
        assertThat(second.getContent()).extracting(PublicRecordRow::recordId).containsExactly(-1L);
    }

    @Test
    void filtersByToolAndReturnsAllTagsAndExactSaveCount() {
        var request = new PublicRecordSearchRequest(" EXP25tool ", List.of(ResultType.IMAGE, ResultType.TEXT),
                List.of(-1L, -2L), RecordSortType.MOST_SAVED, 0, 12);
        var page = repository.searchPublicRecords(request);
        assertThat(page.getContent()).singleElement().satisfies(row -> {
            assertThat(row.savedCount()).isEqualTo(2);
            assertThat(row.tags()).containsExactly("exp25tagA", "exp25tagB");
            assertThat(row.thumbnailKey()).isEqualTo("exp25/image");
            assertThat(row.categoryName()).isEqualTo("exp25cat");
            assertThat(row.nickname()).isEqualTo("maker");
        });
    }

    @Test
    void combinesTagSearchWithResultFilter() {
        assertThat(repository.searchPublicRecords(new PublicRecordSearchRequest(
                "exp25tag", null, null, null, null, null)).getTotalElements()).isOne();
        assertThat(repository.searchPublicRecords(new PublicRecordSearchRequest(
                "exp25tag", List.of(ResultType.VIDEO), null, null, null, null)).getContent()).isEmpty();
    }

    @Test
    void addsSavesToViewsForPopularity() {
        var page = repository.searchPublicRecords(new PublicRecordSearchRequest(
                "exp25", null, null, RecordSortType.POPULAR, null, null));
        assertThat(page.getContent()).extracting(PublicRecordRow::recordId).containsExactly(-1L, -2L);
    }
}
