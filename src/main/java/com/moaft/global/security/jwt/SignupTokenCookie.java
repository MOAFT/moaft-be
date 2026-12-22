package com.moaft.global.security.jwt;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

public final class SignupTokenCookie {
    public static final String NAME = "signup_token";

    private SignupTokenCookie() {
    }

    public static ResponseCookie create(String token, Duration maxAge) {
        return base(token).maxAge(maxAge).build();
    }

    public static ResponseCookie delete(){
        return base("").maxAge(0).build();
    }

    private static ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/auth");
    }

}
