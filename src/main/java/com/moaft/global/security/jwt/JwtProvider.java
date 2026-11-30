package com.moaft.global.security.jwt;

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

    private void checkType(Claims claims, String expected, ErrorCode invlaid) {
        if (!expected.equals(claims.get(TOKEN_TYPE, String.class))) {
            throw new BusinessException(invlaid);
        }
    }

    public Duration getRefreshTokenExpiration() {
        return jwtProperties.refreshTokenExpiration();
    }
}
