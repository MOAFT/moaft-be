package com.moaft.global.security.oauth;

import com.moaft.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class OAuthLoginFailureHandlerTest {

    @Mock CookieAuthorizationRequestRepository cookieAuthorizationRequestRepository;

    private OAuthLoginFailureHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OAuthLoginFailureHandler(cookieAuthorizationRequestRepository);
        ReflectionTestUtils.setField(handler, "feUrl", "http://localhost:5173");
    }

    private OAuth2AuthenticationException oauthError(String code) {
        return new OAuth2AuthenticationException(new OAuth2Error(code));
    }

    private OAuth2AuthenticationException oauthError(String code, Throwable cause) {
        return new OAuth2AuthenticationException(new OAuth2Error(code), cause);
    }

    @Test
    @DisplayName("state 쿠키 없음·불일치 → A006")
    void invalidState() {
        assertThat(handler.resolve("kakao", oauthError("authorization_request_not_found")))
                .isEqualTo(ErrorCode.INVALID_OAUTH_STATE);
        assertThat(handler.resolve("google", oauthError("invalid_state_parameter")))
                .isEqualTo(ErrorCode.INVALID_OAUTH_STATE);
    }

    @Test
    @DisplayName("사용자 취소 → 카카오 A007, 구글 A011")
    void cancelled() {
        assertThat(handler.resolve("kakao", oauthError("access_denied")))
                .isEqualTo(ErrorCode.KAKAO_LOGIN_CANCELLED);
        assertThat(handler.resolve("google", oauthError("access_denied")))
                .isEqualTo(ErrorCode.GOOGLE_LOGIN_CANCELLED);
    }

    @Test
    @DisplayName("인가 코드 만료·재사용 → A008")
    void invalidAuthCode() {
        assertThat(handler.resolve("kakao", oauthError("invalid_grant")))
                .isEqualTo(ErrorCode.INVALID_KAKAO_AUTH_CODE);
    }

    @Test
    @DisplayName("사용자 정보 조회 거부 → A009")
    void invalidToken() {
        assertThat(handler.resolve("kakao", oauthError("invalid_user_info_response")))
                .isEqualTo(ErrorCode.INVALID_KAKAO_TOKEN);
    }

    @Test
    @DisplayName("카카오 서버 5xx·타임아웃 → A010")
    void serverError() {
        HttpServerErrorException serverError = HttpServerErrorException.create(
                HttpStatus.BAD_GATEWAY, "Bad Gateway", HttpHeaders.EMPTY, null, null);

        assertThat(handler.resolve("kakao", oauthError("invalid_token_response", serverError)))
                .isEqualTo(ErrorCode.KAKAO_SERVER_ERROR);
        assertThat(handler.resolve("kakao", oauthError("invalid_user_info_response",
                new ResourceAccessException("timeout"))))
                .isEqualTo(ErrorCode.KAKAO_SERVER_ERROR);
    }

    @Test
    @DisplayName("분류할 수 없는 실패 → C999")
    void unknown() {
        assertThat(handler.resolve("kakao", oauthError("invalid_client")))
                .isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
        assertThat(handler.resolve("kakao", new BadCredentialsException("x")))
                .isEqualTo(ErrorCode.INTERNAL_SERVER_ERROR);
    }

    @Test
    @DisplayName("FE 로그인 페이지로 code를 붙여 리다이렉트하고, 주소에서 provider를 읽는다")
    void redirect() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/auth/google/callback");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(request, response, oauthError("access_denied"));

        assertThat(response.getRedirectedUrl())
                .isEqualTo("http://localhost:5173/login?error=" + ErrorCode.GOOGLE_LOGIN_CANCELLED.getCode());
        verify(cookieAuthorizationRequestRepository).deleteCookie(response);
    }
}