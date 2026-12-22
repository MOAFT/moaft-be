package com.moaft.global.security.oauth;

import com.moaft.domain.user.entity.SocialProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OAuthUserInfoTest {

    @Test
    @DisplayName("카카오: id를 문자열로, properties.nickname을 닉네임으로")
    void kakao() {
        Map<String, Object> attributes = Map.of(
                "id", 5221064900L,
                "properties", Map.of("nickname", "이예영"));

        OAuthUserInfo info = OAuthUserInfo.of("kakao", attributes);

        assertThat(info.provider()).isEqualTo(SocialProvider.KAKAO);
        assertThat(info.oauthId()).isEqualTo("5221064900");
        assertThat(info.nickname()).isEqualTo("이예영");
    }

    @Test
    @DisplayName("카카오: 닉네임 동의를 안 했으면 nickname은 null")
    void kakaoWithoutNickname() {
        OAuthUserInfo info = OAuthUserInfo.of("kakao", Map.of("id", 1L));

        assertThat(info.oauthId()).isEqualTo("1");
        assertThat(info.nickname()).isNull();
    }

    @Test
    @DisplayName("구글: sub와 name")
    void google() {
        OAuthUserInfo info = OAuthUserInfo.of("google", Map.of("sub", "1234", "name", "Yeyeong"));

        assertThat(info.provider()).isEqualTo(SocialProvider.GOOGLE);
        assertThat(info.oauthId()).isEqualTo("1234");
    }

    @Test
    @DisplayName("지원하지 않는 제공자는 예외")
    void unsupported() {
        assertThatThrownBy(() -> OAuthUserInfo.of("naver", Map.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}