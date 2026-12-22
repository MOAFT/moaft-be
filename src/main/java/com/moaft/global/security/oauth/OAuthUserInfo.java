package com.moaft.global.security.oauth;

import com.moaft.domain.user.entity.SocialProvider;

import java.util.Map;

public record OAuthUserInfo (SocialProvider provider, String oauthId, String nickname){
    @SuppressWarnings("unchecked")
    public static OAuthUserInfo of(String registrationId, Map<String, Object> attributes) {
        return switch (registrationId) {
            case "kakao" -> {
                Map<String, Object> properties = (Map<String, Object>) attributes.get("properties");
                String nickname = properties == null ? null : (String) properties.get("nickname");
                yield new OAuthUserInfo(SocialProvider.KAKAO, String.valueOf(attributes.get("id")), nickname);
            }
            case "google" -> new OAuthUserInfo(
                    SocialProvider.GOOGLE, (String) attributes.get("sub"), (String) attributes.get("name"));
            default -> throw new IllegalArgumentException("지원하지 않는 소셜 로그인: " + registrationId);
        };
    }
}
