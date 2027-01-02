package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.MyProfileResponse;
import com.moaft.domain.user.service.UserService;
import com.moaft.global.security.jwt.RefreshTokenCookie;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping("/api/v1/users/me")
    public MyProfileResponse getMyProfile(@AuthenticationPrincipal Long userId) {
        return userService.getMyProfile(userId);
    }

    @DeleteMapping("/user/withdraw")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Long userId) {
        userService.withdraw(userId);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.delete().toString())
                .build();
    }
}
