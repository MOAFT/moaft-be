package com.moaft.global.security.oauth;

import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuthLoginSuccessHandlerTest {

    @Mock UserRepository userRepository;
    @Mock AuthService authService;
    @Mock JwtProvider jwtProvider;
    @InjectMocks OAuthLoginSuccessHandler handler;

    private static final String FE_URL = "http://localhost:5173";
    private static final String KAKAO_ID = "5221064900";

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private OAuth2AuthenticationToken authentication;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(handler, "feUrl", FE_URL); // @Value 대신 직접 넣기
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();

        // 카카오가 돌려주는 사용자 정보 모양 그대로
        Map<String, Object> attributes = Map.of(
                "id", 5221064900L,
                "properties", Map.of("nickname", "이예영"));
        DefaultOAuth2User principal = new DefaultOAuth2User(List.of(), attributes, "id");
        authentication = new OAuth2AuthenticationToken(principal, List.of(), "kakao");
    }

    @Test
    @DisplayName("기존 회원: refresh_token 쿠키를 주고 FE 콜백 페이지로 보낸다")
    void existingUser() throws Exception {
        User user = mock(User.class);
        when(userRepository.findBySocialProviderAndOauthId(SocialProvider.KAKAO, KAKAO_ID))
                .thenReturn(Optional.of(user));
        when(authService.issueTokens(user)).thenReturn(new TokenPair("access", "refresh-token"));
        when(jwtProvider.getRefreshTokenExpiration()).thenReturn(Duration.ofDays(14));
        request.setAttribute(CookieAuthorizationRequestRepository.REDIRECT_REQUEST_ATTR, "/share/test");

        handler.onAuthenticationSuccess(request, response, authentication);

        assertThat(response.getRedirectedUrl())
                .isEqualTo(FE_URL + "/auth/callback/kakao?redirect=/share/test");
        assertThat(response.getHeaders("Set-Cookie"))
                .anySatisfy(c -> assertThat(c).startsWith("refresh_token=refresh-token").contains("Path=/auth"));
        verify(jwtProvider, never()).createSignupToken(any(), any());
    }

    @Test
    @DisplayName("신규 사용자: signup_token 쿠키(10분)를 주고 회원가입 페이지로 보낸다")
    void newUser() throws Exception {
        when(userRepository.findBySocialProviderAndOauthId(SocialProvider.KAKAO, KAKAO_ID))
                .thenReturn(Optional.empty());
        when(jwtProvider.createSignupToken(SocialProvider.KAKAO, KAKAO_ID))
                .thenReturn("signup-token");
        when(jwtProvider.getSignupTokenExpiration()).thenReturn(Duration.ofMinutes(10));
        request.setAttribute(CookieAuthorizationRequestRepository.REDIRECT_REQUEST_ATTR, "/share/test");

        handler.onAuthenticationSuccess(request, response, authentication);

        assertThat(response.getRedirectedUrl()).isEqualTo(FE_URL + "/signup?redirect=/share/test");
        assertThat(response.getHeaders("Set-Cookie"))
                .anySatisfy(c -> assertThat(c).startsWith("signup_token=signup-token").contains("Max-Age=600"));
        verify(authService, never()).issueTokens(any());
    }

    @Test
    @DisplayName("redirect가 없거나 기본값(/)이면 주소에 붙이지 않는다")
    void noRedirect() throws Exception {
        when(userRepository.findBySocialProviderAndOauthId(SocialProvider.KAKAO, KAKAO_ID))
                .thenReturn(Optional.empty());
        when(jwtProvider.createSignupToken(any(), any())).thenReturn("signup-token");
        when(jwtProvider.getSignupTokenExpiration()).thenReturn(Duration.ofMinutes(10));
        request.setAttribute(CookieAuthorizationRequestRepository.REDIRECT_REQUEST_ATTR, "/");

        handler.onAuthenticationSuccess(request, response, authentication);

        assertThat(response.getRedirectedUrl()).isEqualTo(FE_URL + "/signup");
    }
}