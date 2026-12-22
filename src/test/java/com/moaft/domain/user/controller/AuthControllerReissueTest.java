package com.moaft.domain.user.controller;

import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.SignupService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.exception.StaleRefreshTokenException;
import com.moaft.global.security.jwt.JwtProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerReissueTest {

    @Mock AuthService authService;
    @Mock SignupService signupService;
    @Mock JwtProvider jwtProvider;
    @InjectMocks AuthController authController;

    private static final String TOKEN = "refresh-token";

    @Test
    @DisplayName("재발급 성공: 새 refresh_token 쿠키를 설정한다")
    void success() {
        when(authService.reissue(TOKEN)).thenReturn(new TokenPair("access", "new-refresh"));
        when(jwtProvider.getRefreshTokenExpiration()).thenReturn(Duration.ofDays(14));

        ResponseEntity<?> response = authController.reissue(TOKEN);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE))
                .singleElement().asString().startsWith("refresh_token=new-refresh");
    }

    @Test
    @DisplayName("이미 사용된 토큰(동시 요청 등): A004만 응답하고 쿠키는 지우지 않는다")
    void staleTokenKeepsCookie() {
        when(authService.reissue(TOKEN)).thenThrow(new StaleRefreshTokenException());

        ResponseEntity<?> response = authController.reissue(TOKEN);

        assertThat(response.getStatusCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN.getStatus());
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).isNull();   // 삭제 헤더 없음
    }

    @Test
    @DisplayName("그 외 실패(위조·만료 등): 쿠키 삭제 헤더를 보낸다")
    void otherFailureDeletesCookie() {
        when(authService.reissue(TOKEN)).thenThrow(new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN));

        ResponseEntity<?> response = authController.reissue(TOKEN);

        assertThat(response.getStatusCode()).isEqualTo(ErrorCode.INVALID_REFRESH_TOKEN.getStatus());
        assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE))
                .singleElement().asString().contains("Max-Age=0");
    }
}