package com.moaft.global.security.oauth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.nio.charset.StandardCharsets;
import java.util.Set;

public class OAuthAuthorizationRequestResolver implements OAuth2AuthorizationRequestResolver {
    public static final String BASE_URL = "/auth";
    private static final Set<String> PROVIDERS = Set.of("kakao", "google");
    public static final String REDIRECT_ATTR = "redirect";

    // redirect가 너무 길면 인가 요청 쿠키가 브라우저 한도(4KB)를 넘어 버려진다
    private static final int MAX_REDIRECT_BYTES = 512;

    private final DefaultOAuth2AuthorizationRequestResolver delegate;

    public OAuthAuthorizationRequestResolver(ClientRegistrationRepository repository) {
        this.delegate = new DefaultOAuth2AuthorizationRequestResolver(repository, BASE_URL);
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
        if (!isLoginStart(request)) {
            return null;
        }
        return withRequest(request, delegate.resolve(request));
    }

    @Override
    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String clientRegistrationId) {
        if(!isLoginStart(request)) {
            return null;
        }
        return withRequest(request, delegate.resolve(request, clientRegistrationId));
    }

    // 로그인 후 돌아갈 FE 경로를 요청 정보에 같이 담는다 (쿠키에 함께 저장됨)
    private OAuth2AuthorizationRequest withRequest(HttpServletRequest request, OAuth2AuthorizationRequest original) {
        if (original == null) {
            return null;
        }
        String redirect = safeRedirect(request.getParameter("redirect"));
        return OAuth2AuthorizationRequest.from(original)
                .attributes(attrs -> attrs.put(REDIRECT_ATTR, redirect))
                .build();
    }

    // 명세: "/"로 시작하는 FE 내부 경로만 허용, 아니면 "/" (오픈 리다이렉트 방지)
    private String safeRedirect(String redirect) {
        if (redirect == null || !redirect.startsWith("/")
                || redirect.startsWith("//") || redirect.contains("\\")
                || redirect.getBytes(StandardCharsets.UTF_8).length > MAX_REDIRECT_BYTES) {
            return "/";
        }
        return redirect;
    }

    private boolean isLoginStart(HttpServletRequest request) {
        if(!"GET".equals(request.getMethod())) {
            return false;
        }
        String path = request.getRequestURI();
        return PROVIDERS.stream().anyMatch(p -> path.equals(BASE_URL + "/" + p));
    }
}
