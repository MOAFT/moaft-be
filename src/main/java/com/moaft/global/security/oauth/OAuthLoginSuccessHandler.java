package com.moaft.global.security.oauth;

import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.jwt.RefreshTokenCookie;
import com.moaft.global.security.jwt.SignupTokenCookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuthLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final AuthService authService;
    private final JwtProvider jwtProvider;

    @Value("${app.fe-url}")
    private String feUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        try {
            OAuth2AuthenticationToken token = (OAuth2AuthenticationToken) authentication;
            String registrationId = token.getAuthorizedClientRegistrationId(); // "kakao"
            OAuthUserInfo info = OAuthUserInfo.of(registrationId, token.getPrincipal().getAttributes());

            Optional<User> user = userRepository.findBySocialProviderAndOauthId(info.provider(), info.oauthId());

            String target;
            if (user.isPresent()) {
                // 기존 회원: refresh_token 쿠키 → FE 콜백 페이지
                TokenPair tokens = authService.issueTokens(user.get());
                response.addHeader(HttpHeaders.SET_COOKIE, RefreshTokenCookie.create(
                        tokens.refreshToken(), jwtProvider.getRefreshTokenExpiration()).toString());
                target = feUrl + "/auth/callback/" + registrationId;
            } else {
                // 신규 사용자: signup_token 쿠키 → FE 회원가입 페이지
                String signupToken = jwtProvider.createSignupToken(info.provider(), info.oauthId());
                response.addHeader(HttpHeaders.SET_COOKIE, SignupTokenCookie.create(
                        signupToken, jwtProvider.getSignupTokenExpiration()).toString());
                target = feUrl + "/signup";
            }

            String redirect = (String) request.getAttribute(CookieAuthorizationRequestRepository.REDIRECT_REQUEST_ATTR);
            response.sendRedirect(withRedirect(target, redirect));

        } catch (Exception e) {
            // 카카오 로그인은 성공했지만 우리 서버 처리(DB 조회, 토큰 저장 등)에서 실패한 경우
            // 서버 내부 오류도 /login?error=C999 로 리다이렉트
            log.error("OAuth 로그인 후처리 실패", e);
            response.sendRedirect(feUrl + "/login?error=" + ErrorCode.INTERNAL_SERVER_ERROR.getCode());
        }
    }

    // redirect가 없으면 Location에 붙이지 않음 (기본값 "/"도 붙이지 않음)
    private String withRedirect(String target, String redirect) {
        if (redirect == null || redirect.equals("/")) {
            return target;
        }
        return UriComponentsBuilder.fromUriString(target)
                .queryParam("redirect", redirect)
                .encode()
                .build()
                .toUriString();
    }
}