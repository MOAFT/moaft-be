package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.ReissueResponse;
import com.moaft.domain.user.dto.SignupRequest;
import com.moaft.domain.user.dto.UsernameCheckResponse;
import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.SignupService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.exception.StaleRefreshTokenException;
import com.moaft.global.response.ErrorResponse;
import com.moaft.global.security.jwt.JwtProvider;
import com.moaft.global.security.jwt.RefreshTokenCookie;
import com.moaft.global.security.jwt.SignupTokenCookie;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final SignupService signupService;
    private final JwtProvider jwtProvider;

    @PostMapping("/reissue")
    public ResponseEntity<?> reissue(
            @CookieValue(name = RefreshTokenCookie.NAME, required = false) String refreshToken) {
        try {
            TokenPair tokenPair = authService.reissue(refreshToken);
            ResponseCookie cookie = RefreshTokenCookie.create(tokenPair.refreshToken(), jwtProvider.getRefreshTokenExpiration());

            return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(new ReissueResponse(tokenPair.accessToken()));
        } catch (StaleRefreshTokenException e) {
            // 다른 요청이 넣은 새 쿠키를 지우지 않도록 삭제 헤더 없이 응답
            ErrorCode code = e.getErrorCode();
            return ResponseEntity.status(code.getStatus()).body(ErrorResponse.from(code));
        } catch (BusinessException e) {
            ErrorCode code = e.getErrorCode();
            return ResponseEntity.status(code.getStatus())
                    .header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.delete().toString())
                    .body(ErrorResponse.from(code));
        }

    }

    // 신규 사용자: signup_token 쿠키로 가입 → 바로 로그인 (201, access_token + refresh 쿠키, signup 쿠키 삭제)
    @PostMapping("/signup")
    public ResponseEntity<ReissueResponse> signup(
            @CookieValue(name = SignupTokenCookie.NAME, required = false) String signupToken,
            @Valid @RequestBody SignupRequest request) {
        TokenPair tokenPair = signupService.signup(signupToken, request);
        ResponseCookie refreshCookie = RefreshTokenCookie.create(
                tokenPair.refreshToken(), jwtProvider.getRefreshTokenExpiration());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, refreshCookie.toString())
                .header(HttpHeaders.SET_COOKIE, SignupTokenCookie.delete().toString())
                .body(new ReissueResponse(tokenPair.accessToken()));
    }

    // 가입 중인 사용자만 호출 (signup_token 필요)
    @GetMapping("/signup/username-check")
    public ResponseEntity<UsernameCheckResponse> checkUsername(
            @CookieValue(name = SignupTokenCookie.NAME, required = false) String signupToken,
            @RequestParam(required = false) String username) {
        return ResponseEntity.ok(new UsernameCheckResponse(signupService.isUsernameAvailable(signupToken, username)));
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
