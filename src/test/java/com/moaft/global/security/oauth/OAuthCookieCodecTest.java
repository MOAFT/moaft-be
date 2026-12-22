package com.moaft.global.security.oauth;

import com.moaft.global.security.jwt.JwtProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthCookieCodecTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1qd3QtdW5pdC10ZXN0cw==";
    private static final String OTHER_SECRET = "b3RoZXItc2VjcmV0LWtleS1mb3Itand0LXVuaXQtdGVzdA==";

    private OAuthCookieCodec codec;
    private OAuth2AuthorizationRequest request;

    @BeforeEach
    void setUp() {
        codec = codecWith(SECRET);
        request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                .clientId("test-client")
                .redirectUri("http://localhost:8080/auth/kakao/callback")
                .state("state-123")
                .attributes(attrs -> attrs.put(OAuthAuthorizationRequestResolver.REDIRECT_ATTR, "/share/test"))
                .build();
    }

    private OAuthCookieCodec codecWith(String secret) {
        return new OAuthCookieCodec(new JwtProperties(secret, Duration.ofMinutes(30), Duration.ofDays(14)));
    }

    @Test
    @DisplayName("저장한 값을 그대로 되살린다 (state, redirect 유지)")
    void roundTrip() {
        OAuth2AuthorizationRequest decoded = codec.decode(codec.encode(request));

        assertThat(decoded).isNotNull();
        assertThat(decoded.getState()).isEqualTo("state-123");
        String redirect = decoded.getAttribute(OAuthAuthorizationRequestResolver.REDIRECT_ATTR);
        assertThat(redirect).isEqualTo("/share/test");
    }

    @Test
    @DisplayName("본문을 조작하면 null (역직렬화하지 않음)")
    void tamperedBody() {
        String encoded = codec.encode(request);
        String tampered = "A" + encoded.substring(1);

        assertThat(codec.decode(tampered)).isNull();
    }

    @Test
    @DisplayName("다른 키로 서명된 쿠키는 null")
    void otherSecret() {
        String fromOtherServer = codecWith(OTHER_SECRET).encode(request);

        assertThat(codec.decode(fromOtherServer)).isNull();
    }

    @Test
    @DisplayName("형식이 이상한 값은 null")
    void malformed() {
        assertThat(codec.decode("no-dot-value")).isNull();
        assertThat(codec.decode("body.!!!not-base64!!!")).isNull();
    }
}