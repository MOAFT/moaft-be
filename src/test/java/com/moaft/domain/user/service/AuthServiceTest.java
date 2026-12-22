package com.moaft.domain.user.service;

import com.moaft.domain.user.entity.RefreshToken;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.RefreshTokenRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTest {

    @Mock JwtProvider jwtProvider;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @InjectMocks AuthService authService;

    private static final String OLD_TOKEN = "old-refresh-token";
    private User user;

    @BeforeEach
    void setUp() {
        user = mock(User.class); // User는 생성자가 막혀 있음(테스트용 생성)
    }

    private void assertErrorCode(Runnable action, ErrorCode expected) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(expected);
    }

    @Nested
    @DisplayName("토큰 재발급")
    class Reissue {

        @Test
        @DisplayName("옛 토큰을 지우고 새 토큰 저장")
        void success() {
            RefreshToken saved = RefreshToken.create(user, OLD_TOKEN, LocalDateTime.now().plusDays(1));
            when(user.getId()).thenReturn(1L);
            when(jwtProvider.getUserIdFromRefreshToken(OLD_TOKEN)).thenReturn(1L);
            when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(saved));
            when(jwtProvider.createAccessToken(1L)).thenReturn("new-access");
            when(jwtProvider.createRefreshToken(1L)).thenReturn("new-refresh");
            when(jwtProvider.getRefreshTokenExpiration()).thenReturn(Duration.ofDays(14));

            TokenPair result = authService.reissue(OLD_TOKEN);

            assertThat(result.accessToken()).isEqualTo("new-access");
            assertThat(result.refreshToken()).isEqualTo("new-refresh");
            verify(refreshTokenRepository).delete(saved);   // 옛 토큰 삭제 여부

            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenRepository).save(captor.capture());  // 저장된 새 토큰
            assertThat(captor.getValue().getToken()).isEqualTo("new-refresh");
            assertThat(captor.getValue().getUser()).isEqualTo(user);
        }

        @Test
        @DisplayName("쿠키가 없는 경우")
        void noCookie() {
            assertErrorCode(() -> authService.reissue(null), ErrorCode.REFRESH_TOKEN_NOT_FOUND);
            assertErrorCode(() -> authService.reissue(" "), ErrorCode.REFRESH_TOKEN_NOT_FOUND);
            verifyNoInteractions(jwtProvider, refreshTokenRepository);
        }

        @Test
        @DisplayName("만료된 토큰")
        void expired() {
            when(jwtProvider.getUserIdFromRefreshToken(OLD_TOKEN))
                    .thenThrow(new BusinessException(ErrorCode.EXPIRED_REFRESH_TOKEN));
            assertErrorCode(() -> authService.reissue(OLD_TOKEN), ErrorCode.EXPIRED_REFRESH_TOKEN);
            verifyNoMoreInteractions(refreshTokenRepository);
        }

        @Test
        @DisplayName("서명이 잘못된 토큰")
        void invalid() {
            when(jwtProvider.getUserIdFromRefreshToken(OLD_TOKEN))
                    .thenThrow(new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));
            assertErrorCode(() -> authService.reissue(OLD_TOKEN), ErrorCode.INVALID_REFRESH_TOKEN);
            verifyNoInteractions(refreshTokenRepository);
        }
        @Test
        @DisplayName("DB에 없는 토큰(이미 사용된 경우)")
        void notInDb() {
            when(jwtProvider.getUserIdFromRefreshToken(OLD_TOKEN)).thenReturn(1L);
            when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.empty());
            assertErrorCode(() -> authService.reissue(OLD_TOKEN), ErrorCode.INVALID_REFRESH_TOKEN);
            verify(refreshTokenRepository, never()).save(any());
        }

        @Test
        @DisplayName("토큰의 userId와 DB의 user가 다른 경우")
        void userMismatch() {
            RefreshToken saved = RefreshToken.create(user, OLD_TOKEN, LocalDateTime.now().plusDays(1));
            when(user.getId()).thenReturn(2L);
            when(jwtProvider.getUserIdFromRefreshToken(OLD_TOKEN)).thenReturn(1L);
            when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(saved));

            assertErrorCode(() -> authService.reissue(OLD_TOKEN), ErrorCode.INVALID_REFRESH_TOKEN);
            verify(refreshTokenRepository, never()).delete(any());
            verify(refreshTokenRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("로그아웃")
    class Logout{

        @Test
        @DisplayName("DB에 존재하면 삭제")
        void deleteIfExists() {
            RefreshToken saved = RefreshToken.create(user, OLD_TOKEN, LocalDateTime.now().plusDays(1));
            when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.of(saved));
            authService.logout(OLD_TOKEN);
            verify(refreshTokenRepository).delete(saved);
        }

        @Test
        @DisplayName("DB에 존재하지 않는 경우")
        void notInDb() {
            when(refreshTokenRepository.findByToken(OLD_TOKEN)).thenReturn(Optional.empty());
            authService.logout(OLD_TOKEN);  // 에러 나면 실패
            verify(refreshTokenRepository, never()).delete(any());
        }

        @Test
        @DisplayName("쿠키가 없으면 DB 조회 X")
        void noCookie() {
            authService.logout(null);
            authService.logout("");
            verifyNoInteractions(refreshTokenRepository);
        }
    }

}
