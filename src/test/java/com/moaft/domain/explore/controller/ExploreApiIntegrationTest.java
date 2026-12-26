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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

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

    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;

    private MockHttpServletRequestBuilder authenticatedRequest() {
        return get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(252L));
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
