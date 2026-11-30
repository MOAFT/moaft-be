package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.ReissueResponse;
import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.response.ErrorResponse;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.jwt.RefreshTokenCookie;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final JwtProvider jwtProvider;

    @PostMapping("/reissue")
    public ResponseEntity<?> reissue(
            @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken) {
        try {
            TokenPair tokenPair = authService.reissue(refreshToken);
            ResponseCookie cookie = RefreshTokenCookie.create(tokenPair.refreshToken(), jwtProvider.getRefreshTokenExpiration());

            return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(new ReissueResponse(tokenPair.accessToken()));
        } catch (BusinessException e) {
            ErrorCode code = e.getErrorCode();
            return ResponseEntity.status(code.getStatus())
                    .header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.delete().toString())
                    .body(ErrorResponse.from(code));
        }

    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken) {
        authService.logout(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.delete().toString())
                .build();
    }

}
