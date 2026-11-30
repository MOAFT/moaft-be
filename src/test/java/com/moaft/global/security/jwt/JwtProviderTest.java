package com.moaft.global.security.jwt;

import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtProviderTest {
    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1qd3QtdW5pdC10ZXN0cw==";
    private JwtProvider jwtProvider;

    @BeforeEach
    void setUp() {
        jwtProvider = createProvider(Duration.ofMinutes(30), Duration.ofDays(14));
    }

    private JwtProvider createProvider(Duration access, Duration refresh) {
        JwtProvider provider = new JwtProvider(new JwtProperties(SECRET, access, refresh));
        provider.init();
        return provider;
    }

    @Test
    @DisplayName("access token을 발급하고 읽으면 같은 사용자 ID가 나온다")
    void accessToken_roundTrip() {
        String token = jwtProvider.createAccessToken(1L);
        assertThat(jwtProvider.getUserIdFromAccessToken(token)).isEqualTo(1L);
    }

    @Test
    @DisplayName("만료된 토큰 검증(A002)")
    void expiredAccessToken() {
        JwtProvider expiredProvider = createProvider(Duration.ofSeconds(-1), Duration.ofDays(14)); // 만료된 토큰 생성
        String token = expiredProvider.createAccessToken(1L);

        assertThatThrownBy(() -> jwtProvider.getUserIdFromAccessToken(token))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EXPIRED_TOKEN);
    }

    @Test
    @DisplayName("위조된 토큰 검증(A001)")
    void tamperedAccessToken() {
        String token = jwtProvider.createAccessToken(1L) + 'x'; // 토큰에 문자열 하나 추가(위조)

        assertThatThrownBy(() -> jwtProvider.getUserIdFromAccessToken(token))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("refresh token이 access token 자리에 쓰인 경우(A001)")
    void refreshTokenUsedAsAccessToken(){
        String refreshToken = jwtProvider.createRefreshToken(1L);
        assertThatThrownBy(() -> jwtProvider.getUserIdFromAccessToken(refreshToken))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    @DisplayName("만료된 refresh 토큰 검증(A005)")
    void expiredRefreshToken() {
        JwtProvider expiredProvider = createProvider(Duration.ofMinutes(30), Duration.ofDays(-1));
        String token = expiredProvider.createRefreshToken(1L);

        assertThatThrownBy(() -> jwtProvider.getUserIdFromRefreshToken(token))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.EXPIRED_REFRESH_TOKEN);
    }

    @Test
    @DisplayName("이전 토큰 != 현재 토큰")
    void tokensAreUnique() {
        String prior = jwtProvider.createAccessToken(1l);
        String current = jwtProvider.createAccessToken(1L);

        assertThat(prior).isNotEqualTo(current);
    }
}
