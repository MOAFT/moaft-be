package com.moaft.domain.explore.controller;

import com.moaft.domain.explore.ExploreDatabaseTest;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=unused",
        "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=",
        "media.base-url=https://cdn.example.com"
})
@AutoConfigureMockMvc
@ExploreDatabaseTest
class ExploreApiIntegrationTest {

    private static final String PATH = "/api/v1/explore/records";
    private static final String HOME = "/api/v1/explore/home";

    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;

    private MockHttpServletRequestBuilder authenticatedRequest() {
        return get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(252L));
    }

    private MockHttpServletRequestBuilder homeRequest(long userId) {
        return get(HOME).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(userId));
    }

    @Test
    void homeRequiresLogin() throws Exception {
        mvc.perform(get(HOME))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
    }

    @Test
    void homeScopesDraftsAndBookmarksToAuthenticatedUser() throws Exception {
        jdbc.update("""
                insert into saved_record (user_id, record_id, saved_at)
                values (251, 253, now()), (251, 254, now()), (251, null, now())
                """);

        mvc.perform(homeRequest(251))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts.length()").value(1))
                .andExpect(jsonPath("$.drafts[0].record_id").value(253))
                .andExpect(jsonPath("$.drafts[0].updated_at").exists())
                .andExpect(jsonPath("$.recent_bookmarks.length()").value(1))
                .andExpect(jsonPath("$.recent_bookmarks[0].record_id").value(251))
                .andExpect(jsonPath("$.recent_bookmarks[0].saved_at").exists())
                .andExpect(jsonPath("$.recent_bookmarks[0].author.nickname").value("maker"))
                .andExpect(jsonPath("$.recent_bookmarks[0].thumbnail_url").value("https://cdn.example.com/images/card.png"));

        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts.length()").value(0))
                .andExpect(jsonPath("$.recent_bookmarks.length()").value(2));
    }

    @Test
    void homeRanksAllPublishedPublicRecordsByViewsPlusSaves() throws Exception {
        // 255 (10 + 1), 251 (3 + 2), 252 (4 + 0)
        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recent_popular.length()").value(3))
                .andExpect(jsonPath("$.recent_popular[0].record_id").value(255))
                .andExpect(jsonPath("$.recent_popular[1].record_id").value(251))
                .andExpect(jsonPath("$.recent_popular[1].view_count").value(3))
                .andExpect(jsonPath("$.recent_popular[1].saved_count").value(2))
                .andExpect(jsonPath("$.recent_popular[1].author.user_id").value(251))
                .andExpect(jsonPath("$.recent_popular[1].thumbnail_url").value("https://cdn.example.com/images/card.png"))
                .andExpect(jsonPath("$.recent_popular[2].record_id").value(252))
                .andExpect(jsonPath("$.recent_popular[2].saved_count").value(0));
    }

    @Test
    void homeLimitsEachSectionToTenAfterSorting() throws Exception {
        jdbc.update("update saved_record set saved_at = '2025-01-01' where user_id = 252");
        for (int i = 1; i <= 11; i++) {
            jdbc.update("""
                    insert into record (id, user_id, record_type, is_public, status, share_key,
                                        view_count, created_at, updated_at)
                    values (?, 252, 'PRODUCTION', false, 'DRAFT', uuid(), 0, '2025-01-01',
                            date_sub('2026-02-01', interval ? day)),
                           (?, 251, 'VARIATION', true, 'PUBLISHED', uuid(), ?, now(), now())
                    """, -3800 + i, i, -3900 + i, 100 + i);
            jdbc.update("""
                    insert into saved_record (user_id, record_id, saved_at)
                    values (252, ?, date_sub('2026-02-01', interval ? day))
                    """, -3900 + i, i);
        }

        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts.length()").value(10))
                .andExpect(jsonPath("$.drafts[0].record_id").value(-3799))
                .andExpect(jsonPath("$.drafts[9].record_id").value(-3790))
                .andExpect(jsonPath("$.recent_bookmarks.length()").value(10))
                .andExpect(jsonPath("$.recent_bookmarks[0].record_id").value(-3899))
                .andExpect(jsonPath("$.recent_bookmarks[9].record_id").value(-3890))
                .andExpect(jsonPath("$.recent_popular.length()").value(10))
                .andExpect(jsonPath("$.recent_popular[0].record_id").value(-3889))
                .andExpect(jsonPath("$.recent_popular[9].record_id").value(-3898));
    }

    @Test
    void homeBreaksPopularityTiesByDescendingRecordId() throws Exception {
        // 251 (3 + 2), 252 (5 + 0), 255 (4 + 1)
        jdbc.update("update record set view_count = 5 where id = 252");
        jdbc.update("update record set view_count = 4 where id = 255");

        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recent_popular[*].record_id").value(contains(255, 252, 251)));
    }

    @Test
    void homeBreaksDraftUpdateTimeTiesByDescendingRecordId() throws Exception {
        jdbc.update("""
                insert into record (id, user_id, record_type, status, share_key, created_at, updated_at)
                values (-3801, 252, 'PRODUCTION', 'DRAFT', uuid(), '2026-01-01', '2026-02-01'),
                       (-3802, 252, 'VARIATION', 'DRAFT', uuid(), '2026-01-02', '2026-02-01')
                """);

        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts[*].record_id").value(contains(-3801, -3802)));
    }

    @Test
    void homeBreaksBookmarkTimeTiesByDescendingBookmarkId() throws Exception {
        jdbc.update("""
                update saved_record set id = case record_id when 251 then -3811 else -3812 end,
                    saved_at = '2026-02-01'
                where user_id = 252 and record_id in (251, 255)
                """);

        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recent_bookmarks[*].record_id").value(contains(251, 255)));
    }

    @Test
    void homeKeepsRecordsWithNullThumbnailsInAllSections() throws Exception {
        jdbc.update("delete from record_material where record_id = 251");

        mvc.perform(homeRequest(251))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts[0].thumbnail_url").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.recent_bookmarks[0].thumbnail_url").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.recent_popular[1].thumbnail_url").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void homeReturnsEmptyArraysWhenNoRecordsAreAccessible() throws Exception {
        jdbc.update("update record set is_public = false where user_id = 251");
        mvc.perform(homeRequest(252))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.drafts.length()").value(0))
                .andExpect(jsonPath("$.recent_bookmarks.length()").value(0))
                .andExpect(jsonPath("$.recent_popular.length()").value(0));
    }

    @Test
    void returnsAggregatedPopularCreatorsWithDefaultPagination() throws Exception {
        mvc.perform(get("/api/v1/explore/popular-creators")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(252L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.total_elements").value(1))
                .andExpect(jsonPath("$.total_pages").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].user_id").value(251))
                .andExpect(jsonPath("$.content[0].nickname").value("maker"))
                .andExpect(jsonPath("$.content[0].profile_image_url").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.content[0].total_saved_count").value(3));
    }

    @Test
    void pagesOnlyPublishedPublicRecordsInLatestOrder() throws Exception {
        mvc.perform(authenticatedRequest().param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.total_elements").value(3))
                .andExpect(jsonPath("$.total_pages").value(3))
                .andExpect(jsonPath("$.content[0].record_id").value(252))
                .andExpect(jsonPath("$.content[0].saved_count").value(0));

        mvc.perform(authenticatedRequest().param("page", "1").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].record_id").value(251));
    }

    @ParameterizedTest
    @ValueSource(strings = {"스케치", "exploretool", "캐릭터"})
    void combinesFiltersWithoutDuplicatingRecordsOrSaves(String keyword) throws Exception {
        mvc.perform(authenticatedRequest().param("keyword", keyword)
                        .param("categories", "IMAGE_CHARACTER,VIDEO_ETC").param("result_types", "IMAGE,VIDEO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(1))
                .andExpect(jsonPath("$.content[0].saved_count").value(2))
                .andExpect(jsonPath("$.content[0].tags.length()").value(2))
                .andExpect(jsonPath("$.content[0].author.nickname").value("maker"))
                .andExpect(jsonPath("$.content[0].category.code").value("IMAGE_CHARACTER"))
                .andExpect(jsonPath("$.content[0].category.name").value("캐릭터"))
                .andExpect(jsonPath("$.content[0].thumbnail_url").value("https://cdn.example.com/images/card.png"));
    }

    @ParameterizedTest
    @CsvSource({"POPULAR,255,251,252", "MOST_SAVED,251,255,252"})
    void sortsMatchesFromTitleAndDescription(String sort, int first, int second, int third) throws Exception {
        mvc.perform(authenticatedRequest().param("keyword", "탐색").param("sort", sort))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(3))
                .andExpect(jsonPath("$.content[0].record_id").value(first))
                .andExpect(jsonPath("$.content[1].record_id").value(second))
                .andExpect(jsonPath("$.content[2].record_id").value(third));
    }

    @Test
    void searchesVariationToolWithResultTypeFilter() throws Exception {
        mvc.perform(authenticatedRequest().param("keyword", "variationtool").param("result_types", "VIDEO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].record_id").value(252))
                .andExpect(jsonPath("$.content[0].record_type").value("VARIATION"));

        mvc.perform(authenticatedRequest().param("keyword", "variationtool").param("result_types", "IMAGE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void filtersByCategoryCodeWithinSameResultType() throws Exception {
        mvc.perform(authenticatedRequest().param("categories", "IMAGE_GRAPHIC_POSTER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(1))
                .andExpect(jsonPath("$.content[0].record_id").value(255))
                .andExpect(jsonPath("$.content[0].category.code").value("IMAGE_GRAPHIC_POSTER"))
                .andExpect(jsonPath("$.content[0].category.name").value("그래픽·포스터"));
    }

    @Test
    void returnsEmptyPageForConflictingFilters() throws Exception {
        mvc.perform(authenticatedRequest().param("result_types", "VIDEO").param("categories", "IMAGE_CHARACTER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.total_elements").value(0));
    }

    @Test
    void rejectsInvalidPageAndMissingOrWrongToken() throws Exception {
        mvc.perform(authenticatedRequest().param("page", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createRefreshToken(252L)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
    }
}
