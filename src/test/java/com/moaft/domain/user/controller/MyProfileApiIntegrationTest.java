package com.moaft.domain.user.controller;

import com.moaft.global.exception.ErrorCode;
import com.moaft.global.s3.S3FileStorage;
import com.moaft.global.security.jwt.JwtProvider;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

import static org.assertj.core.api.Assertions.assertThat;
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
class MyProfileApiIntegrationTest {

    private static final String PATH = "/api/v1/users/me";

    @Autowired MockMvc mvc;
    @Autowired JwtProvider jwtProvider;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @MockitoBean S3FileStorage storage;

    @BeforeEach
    void setUp() {
        jdbc.update("""
                insert into users (id, username, nickname, social_provider, oauth_id, created_at, updated_at)
                values (-401, 'profile40', '작업자', 'GOOGLE', 'profile40', now(), now()),
                       (-402, 'other40', '다른회원', 'GOOGLE', 'other40', now(), now())
                """);
    }

    private MockHttpServletRequestBuilder myProfile(long userId) {
        return get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(userId));
    }

    @Test
    void returnsDefaultProfileWithoutOptionalFields() throws Exception {
        mvc.perform(myProfile(-401))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"user_id":-401,"username":"profile40","nickname":"작업자",
                         "profile_image_url":null,"bio":null,"interests":[],"external_links":[],
                         "is_profile_public":true}
                        """, JsonCompareMode.STRICT));
        verifyNoInteractions(storage);
    }

    @Test
    void returnsOnlyAuthenticatedMembersPrivateProfile() throws Exception {
        jdbc.update("""
                insert into media_asset (id, storage_key, original_file_name, mime_type, file_size,
                                         media_type, upload_status, created_at, uploaded_at)
                values (-401, 'profiles/me.png', 'me.png', 'image/png', 100, 'IMAGE', 'UPLOADED', now(), now())
                """);
        jdbc.update("""
                update users set profile_image_asset_id = -401, bio = '디자이너', is_profile_public = false
                where id = -401
                """);
        jdbc.update("""
                insert into user_interest (user_id, interest)
                values (-401, 'UI_UX_DESIGN'), (-401, 'BRANDING'), (-402, 'GAME')
                """);
        jdbc.update("""
                insert into user_external_link (id, user_id, url)
                values (-405, -402, 'https://example.com/other'), (-401, -401, 'https://example.com/4'),
                       (-402, -401, 'https://example.com/3'), (-403, -401, 'https://example.com/2'),
                       (-404, -401, 'https://example.com/1')
                """);
        when(storage.presignGet("profiles/me.png")).thenReturn("https://example.com/me.png");

        mvc.perform(myProfile(-401).param("user_id", "-402"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"user_id":-401,"username":"profile40","nickname":"작업자",
                         "profile_image_url":"https://example.com/me.png","bio":"디자이너",
                         "interests":["BRANDING","UI_UX_DESIGN"],
                         "external_links":["https://example.com/1","https://example.com/2","https://example.com/3"],
                         "is_profile_public":false}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void requiresLogin() throws Exception {
        mvc.perform(get(PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
    }

    @Test
    void rejectsMissingMember() throws Exception {
        mvc.perform(myProfile(-403))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.USER_NOT_FOUND.getCode()));
    }

    @Nested
    class ProfileVisibility {
        private static final String VISIBILITY = PATH + "/visibility";

        private MockHttpServletRequestBuilder changeVisibility(long userId, String body) {
            return patch(VISIBILITY)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.createAccessToken(userId))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body);
        }

        private void assertVisibility(long userId, boolean expected) {
            // 테스트 트랜잭션 안에서 변경 감지를 실행하고 DB에 반영된 값을 확인한다.
            entityManager.flush();
            entityManager.clear();
            assertThat(jdbc.queryForObject("select is_profile_public from users where id = ?",
                    Boolean.class, userId)).isEqualTo(expected);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void updatesOnlyMyProfileAndReflectsChangeInGet(boolean target) throws Exception {
            jdbc.update("update users set is_profile_public = ? where id in (-401, -402)", !target);
            jdbc.update("""
                    insert into record (id, user_id, record_type, is_public, status, share_key, created_at, updated_at)
                    values (-421, -401, 'PRODUCTION', true, 'PUBLISHED', uuid(), now(), now()),
                           (-422, -401, 'VARIATION', false, 'PUBLISHED', uuid(), now(), now())
                    """);

            mvc.perform(changeVisibility(-401, "{\"is_profile_public\":" + target + "}").param("user_id", "-402"))
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            assertVisibility(-401, target);
            assertVisibility(-402, !target);
            assertThat(jdbc.queryForList("select is_public from record where user_id = -401 order by id desc",
                    Boolean.class)).containsExactly(true, false);
            mvc.perform(myProfile(-401))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.is_profile_public").value(target));
        }

        @Test
        void repeatedPrivateRequestKeepsProfilePrivate() throws Exception {
            for (int i = 0; i < 2; i++) {
                mvc.perform(changeVisibility(-401, "{\"is_profile_public\":false}"))
                        .andExpect(status().isNoContent());
                assertVisibility(-401, false);
            }
        }

        @ParameterizedTest
        @ValueSource(strings = {"{}", "{\"is_profile_public\":null}", "{\"is_profile_public\":\"invalid\"}"})
        void rejectsInvalidInputWithoutChangingVisibility(String body) throws Exception {
            mvc.perform(changeVisibility(-401, body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
            assertVisibility(-401, true);
        }

        @ParameterizedTest
        @CsvSource({
                "false, '\"true\"'", "true, '\"false\"'",
                "false, 1", "true, 0", "false, 2", "false, -1",
                "false, 1.0", "false, [true]", "false, {}"
        })
        void rejectsNonBooleanValuesWithoutChangingVisibility(boolean initial, String value) throws Exception {
            jdbc.update("update users set is_profile_public = ? where id = -401", initial);

            mvc.perform(changeVisibility(-401, "{\"is_profile_public\":" + value + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
            assertVisibility(-401, initial);
        }

        @Test
        void requiresLogin() throws Exception {
            mvc.perform(patch(VISIBILITY).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"is_profile_public\":false}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
        }

        @Test
        void rejectsMissingMember() throws Exception {
            mvc.perform(changeVisibility(-403, "{\"is_profile_public\":false}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value(ErrorCode.USER_NOT_FOUND.getCode()));
        }
    }
}
