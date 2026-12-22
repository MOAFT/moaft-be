package com.moaft.global.security.oauth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthAuthorizationRequestResolverTest {

    private OAuthAuthorizationRequestResolver resolver;

    @BeforeEach
    void setUp() {
        // yml 대신 테스트용 카카오 등록 정보를 직접 만듦
        ClientRegistration kakao = ClientRegistration.withRegistrationId("kakao")
                .clientId("test-client")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/auth/{registrationId}/callback")
                .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                .tokenUri("https://kauth.kakao.com/oauth/token")
                .build();
        resolver = new OAuthAuthorizationRequestResolver(new InMemoryClientRegistrationRepository(kakao));
    }

    private MockHttpServletRequest get(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        return request;
    }

    @Test
    @DisplayName("GET /auth/kakao는 카카오 로그인 요청을 만들고 state를 생성한다")
    void loginStart() {
        OAuth2AuthorizationRequest result = resolver.resolve(get("/auth/kakao"));

        assertThat(result).isNotNull();
        assertThat(result.getState()).isNotBlank();
        assertThat(result.getAuthorizationUri()).isEqualTo("https://kauth.kakao.com/oauth/authorize");
    }

    @Test
    @DisplayName("재발급·로그아웃 요청은 가로채지 않는다")
    void doesNotInterceptOtherAuthApis() {
        MockHttpServletRequest reissue = new MockHttpServletRequest("POST", "/auth/reissue");
        MockHttpServletRequest logout = new MockHttpServletRequest("POST", "/auth/logout");

        assertThat(resolver.resolve(reissue)).isNull();
        assertThat(resolver.resolve(logout)).isNull();
        assertThat(resolver.resolve(get("/auth/reissue"))).isNull();
    }

    @Test
    @DisplayName("내부 경로 redirect는 그대로 담는다")
    void validRedirect() {
        MockHttpServletRequest request = get("/auth/kakao");
        request.setParameter("redirect", "/share/test");

        OAuth2AuthorizationRequest result = resolver.resolve(request);

        String redirect = result.getAttribute(OAuthAuthorizationRequestResolver.REDIRECT_ATTR);
        assertThat(redirect).isEqualTo("/share/test");
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://evil.com", "//evil.com", "/\\evil.com", "share/test"})
    @DisplayName("외부 주소나 잘못된 redirect는 기본값(/)으로 바꾼다 (오픈 리다이렉트 방지)")
    void invalidRedirect(String redirect) {
        MockHttpServletRequest request = get("/auth/kakao");
        request.setParameter("redirect", redirect);

        OAuth2AuthorizationRequest result = resolver.resolve(request);

        String saved = result.getAttribute(OAuthAuthorizationRequestResolver.REDIRECT_ATTR);
        assertThat(saved).isEqualTo("/");
    }
}