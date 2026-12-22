package com.moaft.global.security.jwt;

import com.moaft.domain.user.entity.SocialProvider;

public record SignupTokenClaims(SocialProvider provider, String oauthId) {
}
