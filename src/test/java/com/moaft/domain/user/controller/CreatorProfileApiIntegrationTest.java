package com.moaft.domain.user.controller;

import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import com.moaft.global.security.jwt.JwtProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.ai.google.genai.api-key=unused",
        "jwt.secret=YWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWFhYWE=",
        "spring.datasource.url=${PROFILE_TEST_DB_URL}",
        "spring.datasource.username=${PROFILE_TEST_DB_USERNAME}",
        "spring.datasource.password=${PROFILE_TEST_DB_PASSWORD}",
        "spring.jpa.hibernate.ddl-auto=none"
})
@ActiveProfiles("test")
@EnabledIfEnvironmentVariable(named = "PROFILE_TEST_DB_URL",
        matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/moaft_profile_test")
@AutoConfigureMockMvc
@Transactional
class CreatorProfileApiIntegrationTest {

    private static final String PATH = "/api/v1/users/{userId}";
    private static final long CREATOR = -441L;
    private static final long VIEWER = -442L;

    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @MockitoBean S3FileStorage storage;

    @BeforeEach
    void setUp() {
        jdbc.update("""
                insert into users (id, username, nickname, social_provider, oauth_id, email, created_at, updated_at)
                values (?, 'creator44', '제작자', 'GOOGLE', 'creator44', 'private@example.com', now(), now()),
                       (?, 'viewer44', '조회자', 'GOOGLE', 'viewer44', null, now(), now())
                """, CREATOR, VIEWER);
    }

    private String token(long userId) {
        return "Bearer " + jwtProvider.createAccessToken(userId);
    }

    private MockHttpServletRequestBuilder profile(long viewerId, long creatorId) {
        return get(PATH, creatorId).header(HttpHeaders.AUTHORIZATION, token(viewerId));
    }

    private void attachImage() {
        jdbc.update("""
                insert into media_asset (id, storage_key, original_file_name, mime_type, file_size,
                                         media_type, upload_status, created_at, uploaded_at)
                values (-441, 'profiles/creator.png', 'creator.png', 'image/png', 100, 'IMAGE', 'UPLOADED', now(), now())
                """);
        jdbc.update("update users set profile_image_asset_id = -441 where id = ?", CREATOR);
    }

    @Test
    void returnsOnlyCreatorsPublicFieldsAndFirstThreeLinks() throws Exception {
        attachImage();
        jdbc.update("update users set bio = '디자이너' where id = ?", CREATOR);
        jdbc.update("""
                insert into user_interest (user_id, interest)
                values (?, 'UI_UX_DESIGN'), (?, 'BRANDING'), (?, 'GAME')
                """, CREATOR, CREATOR, VIEWER);
        jdbc.update("""
                insert into user_external_link (id, user_id, url)
                values (-445, ?, 'https://example.com/viewer'), (-441, ?, 'https://example.com/4'),
                       (-442, ?, 'https://example.com/3'), (-443, ?, 'https://example.com/2'),
                       (-444, ?, 'https://example.com/1')
                """, VIEWER, CREATOR, CREATOR, CREATOR, CREATOR);
        when(storage.presignGet("profiles/creator.png")).thenReturn("https://example.com/creator.png");

        mvc.perform(profile(VIEWER, CREATOR))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"user_id":-441,"username":"creator44","nickname":"제작자",
                         "profile_image_url":"https://example.com/creator.png","bio":"디자이너",
                         "interests":["BRANDING","UI_UX_DESIGN"],
                         "external_links":["https://example.com/1","https://example.com/2","https://example.com/3"]}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void returnsNullsAndEmptyArraysForMissingOptionalFields() throws Exception {
        mvc.perform(profile(VIEWER, CREATOR))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"user_id":-441,"username":"creator44","nickname":"제작자",
                         "profile_image_url":null,"bio":null,"interests":[],"external_links":[]}
                        """, JsonCompareMode.STRICT));
        verifyNoInteractions(storage);
    }

    @ParameterizedTest
    @ValueSource(longs = {VIEWER, CREATOR})
    void hidesPrivateProfileEvenFromOwnerOnCreatorRoute(long viewerId) throws Exception {
        attachImage();
        jdbc.update("update users set is_profile_public = false where id = ?", CREATOR);

        mvc.perform(profile(viewerId, CREATOR))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.USER_NOT_FOUND.getCode()));
        verifyNoInteractions(storage);
    }

    @Test
    void visibilityChangesAffectCreatorRouteAndKeepOwnerAccessThroughMe() throws Exception {
        for (boolean visible : new boolean[]{false, true}) {
            mvc.perform(patch("/api/v1/users/me/visibility")
                            .header(HttpHeaders.AUTHORIZATION, token(CREATOR))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"is_profile_public\":" + visible + "}"))
                    .andExpect(status().isNoContent());
            entityManager.flush();
            entityManager.clear();

            mvc.perform(get("/api/v1/users/me").header(HttpHeaders.AUTHORIZATION, token(CREATOR)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.user_id").value(CREATOR))
                    .andExpect(jsonPath("$.is_profile_public").value(visible));
            mvc.perform(profile(VIEWER, CREATOR))
                    .andExpect(visible ? status().isOk() : status().isNotFound());
        }
    }

    @Test
    void rejectsNonNumericCreatorId() throws Exception {
        mvc.perform(get(PATH, "abc").header(HttpHeaders.AUTHORIZATION, token(VIEWER)))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(storage);
    }

    @Test
    void rejectsMissingCreator() throws Exception {
        mvc.perform(profile(VIEWER, -443L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.USER_NOT_FOUND.getCode()));
    }

    @Test
    void requiresLoginEvenForPublicCreator() throws Exception {
        mvc.perform(get(PATH, CREATOR))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
    }
}
