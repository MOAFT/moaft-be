package com.moaft.global.security.jwt;

import com.moaft.domain.user.entity.SocialProvider;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtProvider {

    private static final String TOKEN_TYPE = "type";
    private static final String ACCESS = "access";
    private static final String REFRESH = "refresh";
    private static final String SIGNUP = "signup";
    private static final String PROVIDER = "provider";

    private static final Duration SIGNUP_TOKEN_EXPIRATION = Duration.ofMinutes(10);

    private final JwtProperties jwtProperties;
    private SecretKey key;

    @PostConstruct
    void init() {
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.secret()));
    }

    // 발급
    public String createAccessToken(Long userId) {
        return createToken(userId, ACCESS, jwtProperties.accessTokenExpiration());
    }

    public String createRefreshToken(Long userId) {
        return createToken(userId, REFRESH, jwtProperties.refreshTokenExpiration());
    }

    private String createToken(Long userId, String type, Duration validity) {
        Date now = new Date();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(String.valueOf(userId))
                .claim(TOKEN_TYPE, type)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + validity.toMillis()))
                .signWith(key)
                .compact();
    }

    // 검증
    public Long getUserIdFromAccessToken(String token) {
        Claims claims = parse(token, ErrorCode.EXPIRED_TOKEN, ErrorCode.INVALID_TOKEN);
        checkType(claims, ACCESS, ErrorCode.INVALID_TOKEN);
        return Long.valueOf(claims.getSubject());
    }

    public Long getUserIdFromRefreshToken(String token) {
        Claims claims = parse(token, ErrorCode.EXPIRED_REFRESH_TOKEN, ErrorCode.INVALID_REFRESH_TOKEN);
        checkType(claims, REFRESH, ErrorCode.INVALID_REFRESH_TOKEN);
        return Long.valueOf(claims.getSubject());
    }

    private Claims parse(String token, ErrorCode expired, ErrorCode invalid) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (ExpiredJwtException e) {
            throw new BusinessException(expired);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(invalid);
        }
    }

    private void checkType(Claims claims, String expected, ErrorCode invalid) {
        if (!expected.equals(claims.get(TOKEN_TYPE, String.class))) {
            throw new BusinessException(invalid);
        }
    }

    public Duration getRefreshTokenExpiration() {
        return jwtProperties.refreshTokenExpiration();
    }

    public String createSignupToken(SocialProvider provider, String oauthId) {
        Date now = new Date();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(oauthId)
                .claim(TOKEN_TYPE, SIGNUP)
                .claim(PROVIDER, provider.name())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + SIGNUP_TOKEN_EXPIRATION.toMillis()))
                .signWith(key)
                .compact();
    }

    public Duration getSignupTokenExpiration() {
        return SIGNUP_TOKEN_EXPIRATION;
    }

    // signup_token에서 소셜 계정 정보를 꺼낸다 → 없음·만료·위조·타입 불일치 모두 A015
    public SignupTokenClaims parseSignupToken(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN);
        }
        Claims claims = parse(token, ErrorCode.INVALID_SIGNUP_TOKEN, ErrorCode.INVALID_SIGNUP_TOKEN);
        checkType(claims, SIGNUP, ErrorCode.INVALID_SIGNUP_TOKEN);

        String oauthId = claims.getSubject();
        String provider = claims.get(PROVIDER, String.class);
        if (oauthId == null || oauthId.isBlank() || provider == null) {
            throw new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN);
        }
        try {
            return new SignupTokenClaims(SocialProvider.valueOf(provider), oauthId);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN);
        }
    }
}
