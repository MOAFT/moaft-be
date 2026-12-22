package com.moaft.global.security.jwt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

public class RefreshTokenCookieTest {
    @Test
    @DisplayName("refresh_token 쿠키는 HttpOnly, Secure, SameSite=Lax, Path=/auth")
    void create() {
        String cookie = RefreshTokenCookie.create("token", Duration.ofDays(14)).toString();

        assertThat(cookie)
                .startsWith("refresh_token=token")
                .contains("Path=/auth", "Max-Age=1209600", "Secure", "HttpOnly", "SameSite=Lax");
    }

    @Test
    @DisplayName("삭제 쿠키는 같은 이름·Path에 Max-Age=0")
    void delete() {
        String cookie = RefreshTokenCookie.delete().toString();

        assertThat(cookie)
                .startsWith("refresh_token=;")
                .contains("Path=/auth", "Max-Age=0");
    }

}
