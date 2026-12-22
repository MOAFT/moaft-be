package com.moaft.global.security.oauth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class CookieAuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {
    public static final String COOKIE_NAME = "oauth2_auth_request";
    private static final Duration MAX_AGE = Duration.ofMinutes(3);

    private final OAuthCookieCodec codec;

    public static final String REDIRECT_REQUEST_ATTR = "oauthRedirect";

    // 콜백에서 쿠키를 꺼내 요청 정보로 되살림 (Spring이 state 비교에 사용)
    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return codec.decode(cookie.getValue());
            }
        }
        return null;
    }
    // 로그인 시작 시 쿠키에 저장
    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest,
                                         HttpServletRequest request, HttpServletResponse response) {
        if (authorizationRequest == null) {
            deleteCookie(response);
            return;
        }
        ResponseCookie cookie = base(codec.encode(authorizationRequest)).maxAge(MAX_AGE).build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    // 콜백 처리 시 꺼내고 바로 삭제 (명세: 성공·실패와 관계없이 삭제)
    // 꺼낸 redirect 값은 성공 핸들러가 쓸 수 있도록 요청에 담아 둠
    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request,
                                                                 HttpServletResponse response) {
        OAuth2AuthorizationRequest saved = loadAuthorizationRequest(request);
        if (saved != null) {
            request.setAttribute(REDIRECT_REQUEST_ATTR,
                    saved.getAttribute(OAuthAuthorizationRequestResolver.REDIRECT_ATTR));
        }
        deleteCookie(response);
        return saved;
    }

    public void deleteCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, base("").maxAge(0).build().toString());
    }

    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax") // 명세: 카카오에서 돌아오는 요청이라 Strict면 쿠키가 안 옴
                .path("/auth");
    }

}
