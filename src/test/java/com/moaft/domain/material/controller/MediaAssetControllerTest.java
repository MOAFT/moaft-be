package com.moaft.domain.material.controller;

import com.moaft.domain.material.dto.MediaAssetDto;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.material.service.MediaAssetService;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.SecurityConfig;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.oauth.CookieAuthorizationRequestRepository;
import com.moaft.global.security.oauth.OAuthLoginFailureHandler;
import com.moaft.global.security.oauth.OAuthLoginSuccessHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MediaAssetController.class)
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class MediaAssetControllerTest {

    private static final String ISSUE_PATH = "/media-assets/presigned-urls";
    private static final String COMPLETE_PATH = "/media-assets/10/complete";
    private static final String DELETE_PATH = "/media-assets/10";
    private static final String TOKEN = "Bearer valid";
    private static final String BODY = """
            {"original_file_name":"video.mp4","file_size":1000,"mime_type":"video/mp4"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean MediaAssetService mediaAssetService;
    @MockitoBean JwtProvider jwtProvider;
    @MockitoBean ClientRegistrationRepository clientRegistrationRepository;
    @MockitoBean CookieAuthorizationRequestRepository cookieAuthorizationRequestRepository;
    @MockitoBean OAuthLoginSuccessHandler loginSuccessHandler;
    @MockitoBean OAuthLoginFailureHandler loginFailureHandler;

    @BeforeEach
    void login() {
        when(jwtProvider.getUserIdFromAccessToken("valid")).thenReturn(1L);
    }

    @Test
    @DisplayName("URL 발급: 200, 요청·응답이 snake_case로 매핑된다")
    void issueUploadUrl() throws Exception {
        MediaAssetDto.IssueUploadUrlRequestDto request =
                new MediaAssetDto.IssueUploadUrlRequestDto("video.mp4", 1000L, "video/mp4");
        when(mediaAssetService.issueUploadUrl(1L, request)).thenReturn(new MediaAssetDto.IssueUploadUrlResponseDto(
                10L, "upload-url", "thumbnail-upload-url", LocalDateTime.of(2026, 12, 30, 1, 30)));

        mvc.perform(post(ISSUE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media_asset_id").value(10))
                .andExpect(jsonPath("$.upload_url").value("upload-url"))
                .andExpect(jsonPath("$.thumbnail_upload_url").value("thumbnail-upload-url"))
                .andExpect(jsonPath("$.expires_at").exists());
    }

    @ParameterizedTest
    @MethodSource("invalidIssueBodies")
    @DisplayName("URL 발급: 입력값이 잘못되면 400 INVALID_INPUT (서비스 호출 없음)")
    void issueUploadUrlInvalidInput(String body) throws Exception {
        mvc.perform(post(ISSUE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
        verifyNoInteractions(mediaAssetService);
    }

    static Stream<String> invalidIssueBodies() {
        return Stream.of(
                BODY.replace("video.mp4", " "),                  // 파일명이 공백
                BODY.replace("video.mp4", "a".repeat(256)),      // 파일명 255자 초과
                BODY.replace("1000", "0"),                       // 크기가 0
                BODY.replace("1000", "null"),                    // 크기 누락
                BODY.replace("\"video/mp4\"", "null")            // MIME 타입 누락
        );
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class,
            names = {"USER_NOT_FOUND", "MEDIA_ASSET_SIZE_EXCEEDED", "MEDIA_ASSET_UNSUPPORTED_TYPE"})
    @DisplayName("URL 발급: 서비스 에러는 ErrorCode의 상태·코드로 응답한다")
    void issueUploadUrlError(ErrorCode errorCode) throws Exception {
        when(mediaAssetService.issueUploadUrl(any(), any())).thenThrow(new BusinessException(errorCode));

        mvc.perform(post(ISSUE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().is(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.code").value(errorCode.getCode()));
    }

    @Test
    @DisplayName("완료 처리: 200, 썸네일이 없으면 thumbnail_url은 null")
    void completeUpload() throws Exception {
        when(mediaAssetService.completeUpload(1L, 10L)).thenReturn(
                new MediaAssetDto.CompleteUploadResponseDto(10L, MaterialType.VIDEO, "file-url", null));

        mvc.perform(post(COMPLETE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media_asset_id").value(10))
                .andExpect(jsonPath("$.media_type").value("VIDEO"))
                .andExpect(jsonPath("$.file_url").value("file-url"))
                .andExpect(jsonPath("$.thumbnail_url").value(nullValue()));
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"MEDIA_ASSET_NOT_UPLOADED", "MEDIA_ASSET_ACCESS_DENIED",
            "MEDIA_ASSET_NOT_FOUND", "MEDIA_ASSET_SIZE_EXCEEDED", "MEDIA_STORAGE_ERROR"})
    @DisplayName("완료 처리: 서비스 에러는 ErrorCode의 상태·코드로 응답한다")
    void completeUploadError(ErrorCode errorCode) throws Exception {
        when(mediaAssetService.completeUpload(1L, 10L)).thenThrow(new BusinessException(errorCode));

        mvc.perform(post(COMPLETE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().is(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.code").value(errorCode.getCode()));
    }

    @Test
    @DisplayName("삭제: 204, 로그인한 유저와 파일 ID를 서비스로 넘긴다")
    void deleteMediaAsset() throws Exception {
        mvc.perform(delete(DELETE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().isNoContent());

        verify(mediaAssetService).deleteMediaAsset(1L, 10L);
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"MEDIA_ASSET_ACCESS_DENIED", "MEDIA_ASSET_NOT_FOUND",
            "MEDIA_ASSET_IN_USE", "MEDIA_STORAGE_ERROR"})
    @DisplayName("삭제: 서비스 에러는 ErrorCode의 상태·코드로 응답한다")
    void deleteMediaAssetError(ErrorCode errorCode) throws Exception {
        doThrow(new BusinessException(errorCode)).when(mediaAssetService).deleteMediaAsset(1L, 10L);

        mvc.perform(delete(DELETE_PATH).header(HttpHeaders.AUTHORIZATION, TOKEN))
                .andExpect(status().is(errorCode.getStatus().value()))
                .andExpect(jsonPath("$.code").value(errorCode.getCode()));
    }

    @Test
    @DisplayName("토큰이 없으면 세 API 모두 401 INVALID_TOKEN")
    void requiresLogin() throws Exception {
        mvc.perform(post(ISSUE_PATH).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_TOKEN.getCode()));
        mvc.perform(post(COMPLETE_PATH)).andExpect(status().isUnauthorized());
        mvc.perform(delete(DELETE_PATH)).andExpect(status().isUnauthorized());
        verifyNoInteractions(mediaAssetService);
    }
}
