package com.moaft.domain.explore.controller;

import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=${EXPLORE_TEST_DB_URL}",
        "spring.datasource.username=${EXPLORE_TEST_DB_USERNAME}",
        "spring.datasource.password=${EXPLORE_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.ai.google.genai.api-key=unused",
        "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=",
        "media.base-url=https://cdn.example.com"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "EXPLORE_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/moaft_explore_test(?:[?].*)?")
@Transactional
@Sql("/explore/public-records.sql")
class ExploreApiIntegrationTest {

    private static final String PATH = "/api/v1/explore/records";

    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;

    private MockHttpServletRequestBuilder authenticatedRequest() {
        return get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(252L));
    }

    @Test
    void pagesOnlyPublishedPublicRecordsInLatestOrder() throws Exception {
        mvc.perform(authenticatedRequest().param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.total_elements").value(2))
                .andExpect(jsonPath("$.total_pages").value(2))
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
                        .param("category_ids", "251,252").param("result_types", "IMAGE,VIDEO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(1))
                .andExpect(jsonPath("$.content[0].saved_count").value(2))
                .andExpect(jsonPath("$.content[0].tags.length()").value(2))
                .andExpect(jsonPath("$.content[0].author.nickname").value("maker"))
                .andExpect(jsonPath("$.content[0].category.name").value("디자인"))
                .andExpect(jsonPath("$.content[0].thumbnail_url").value("https://cdn.example.com/images/card.png"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"POPULAR", "MOST_SAVED"})
    void sortsMatchesFromTitleAndDescription(String sort) throws Exception {
        mvc.perform(authenticatedRequest().param("keyword", "탐색").param("sort", sort))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(2))
                .andExpect(jsonPath("$.content[0].record_id").value(251))
                .andExpect(jsonPath("$.content[1].record_id").value(252));
    }

    @Test
    void returnsEmptyPageForConflictingFilters() throws Exception {
        mvc.perform(authenticatedRequest().param("result_types", "VIDEO").param("category_ids", "251"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.total_elements").value(0));
    }

    @Test
    void rejectsInvalidPageAndMissingOrWrongToken() throws Exception {
        mvc.perform(authenticatedRequest().param("page", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("A001"));
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createRefreshToken(252L)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("A001"));
    }
}
