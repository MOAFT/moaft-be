package com.moaft.domain.user.service;

import com.moaft.domain.user.entity.RefreshToken;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.RefreshTokenRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.exception.StaleRefreshTokenException;
import com.moaft.global.security.jwt.JwtProvider;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private final JwtProvider jwtProvider;
    private final RefreshTokenRepository refreshTokenRepository;

    public TokenPair reissue(String refreshToken) {
        // 쿠키가 없음 → A003
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.REFRESH_TOKEN_NOT_FOUND);
        }

        // 서명·만료·타입 검증 → A004 / A005
        Long userId = jwtProvider.getUserIdFromRefreshToken(refreshToken);

        // DB에 있는 토큰인지 확인 (이미 쓴 토큰이면 없음) → A004
        RefreshToken saved = refreshTokenRepository.findByToken(refreshToken)
                .orElseThrow(StaleRefreshTokenException::new);

        User user = saved.getUser();
        if (!user.getId().equals(userId)) {
            throw new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN);
        }

        // 동시에 다른 요청이 먼저 이 토큰을 사용했다면 0 → A004
        if (refreshTokenRepository.deleteByToken(refreshToken) == 0) {
            throw new StaleRefreshTokenException();
        }

        return issueTokens(user);
    }

    public TokenPair issueTokens(User user) {
        String accessToken = jwtProvider.createAccessToken(user.getId());
        String refreshToken = jwtProvider.createRefreshToken(user.getId());

        LocalDateTime expiredAt = LocalDateTime.now().plus(jwtProvider.getRefreshTokenExpiration());
        refreshTokenRepository.save(RefreshToken.create(user, refreshToken, expiredAt));

        return new TokenPair(accessToken, refreshToken);
    }

    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.deleteByToken(refreshToken);
    }
}
