package com.moaft.domain.explore.controller;

import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSortType;
import com.moaft.domain.explore.service.ExploreService;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.response.PageResponse;
import com.moaft.global.security.SecurityConfig;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.oauth.CookieAuthorizationRequestRepository;
import com.moaft.global.security.oauth.OAuthLoginFailureHandler;
import com.moaft.global.security.oauth.OAuthLoginSuccessHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.stream.LongStream;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ExploreController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class ExploreControllerTest {

    private static final String PATH = "/api/v1/explore/records";
    private static final String CREATORS_PATH = "/api/v1/explore/popular-creators";

    @Autowired MockMvc mvc;
    @MockitoBean ExploreService exploreService;
    @MockitoBean JwtProvider jwtProvider;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;
    @MockitoBean CookieAuthorizationRequestRepository cookieAuthorizationRequestRepository;
    @MockitoBean OAuthLoginSuccessHandler loginSuccessHandler;
    @MockitoBean OAuthLoginFailureHandler loginFailureHandler;

    @ParameterizedTest
    @CsvSource({
            "'', 0, 10",
            "?page=2, 2, 10",
            "?size=100, 0, 100",
            "?page=0&size=1, 0, 1",
            "?page=2&size=5, 2, 5"
    })
    void bindsCreatorPaginationAndDefaultsMissingValues(String query, int page, int size) throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        when(exploreService.getPopularCreators(new PopularCreatorListRequest(page, size)))
                .thenReturn(new PageResponse<>(List.of(), page, size, 0, 0));

        mvc.perform(get(CREATORS_PATH + query).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(page))
                .andExpect(jsonPath("$.size").value(size))
                .andExpect(jsonPath("$.total_elements").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=invalid"})
    void rejectsInvalidCreatorPagination(String query) throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        mvc.perform(get(CREATORS_PATH + "?" + query).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
        verifyNoInteractions(exploreService);
    }

    @Test
    void requiresLoginForPopularCreators() throws Exception {
        mvc.perform(get(CREATORS_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("A001"));
        verifyNoInteractions(exploreService);
    }

    @Test
    void returnsDefaultPage() throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        var request = new PublicRecordSearchRequest(null, List.of(), List.of(), RecordSortType.LATEST, 0, 12);
        when(exploreService.searchPublicRecords(request)).thenReturn(new PageResponse<>(List.of(), 0, 12, 0, 0));

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.total_elements").value(0))
                .andExpect(jsonPath("$.total_pages").value(0));
    }

    @Test
    void forwardsSearchFiltersAndPagination() throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        var request = new PublicRecordSearchRequest("캐릭터", List.of(MaterialType.IMAGE, MaterialType.VIDEO),
                List.of(1L, 2L), RecordSortType.MOST_SAVED, 2, 5);
        when(exploreService.searchPublicRecords(request)).thenReturn(new PageResponse<>(List.of(), 2, 5, 8, 2));

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .param("keyword", "캐릭터").param("result_types", "IMAGE,VIDEO")
                        .param("category_ids", "1,2").param("sort", "MOST_SAVED")
                        .param("page", "2").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total_elements").value(8));
    }

    @Test
    void acceptsUpperBounds() throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        var ids = LongStream.rangeClosed(1, 100).boxed().toList();
        var request = new PublicRecordSearchRequest("가".repeat(100), List.of(MaterialType.values()),
                ids, RecordSortType.LATEST, 0, 100);
        when(exploreService.searchPublicRecords(request)).thenReturn(new PageResponse<>(List.of(), 0, 100, 0, 0));

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .param("keyword", request.keyword()).param("size", "100")
                        .param("category_ids", ids.stream().map(String::valueOf).toArray(String[]::new))
                        .param("result_types", "IMAGE,VIDEO,TEXT,LINK,FILE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));
    }

    @Test
    void rejectsOversizedKeywordAndCategoryList() throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer valid").param("keyword", "가".repeat(101)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer valid")
                        .param("category_ids", "1,".repeat(100) + "1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("C001"));
        verifyNoInteractions(exploreService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "sort=INVALID", "result_types=INVALID",
            "category_ids=0", "result_types=IMAGE,VIDEO,TEXT,LINK,FILE,IMAGE"})
    void rejectsInvalidInput(String query) throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);

        mvc.perform(get(PATH + "?" + query).header(HttpHeaders.AUTHORIZATION, "Bearer valid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C001"));
        verifyNoInteractions(exploreService);
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("A001"));
        verifyNoInteractions(exploreService);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        when(jwtProvider.getUserIdFromAccessToken("expired")).thenThrow(new BusinessException(ErrorCode.EXPIRED_TOKEN));

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer expired"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("A002"));
        verifyNoInteractions(exploreService);
    }
}
