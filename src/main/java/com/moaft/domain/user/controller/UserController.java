package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.CreatorProfileResponse;
import com.moaft.domain.user.dto.MyProfileResponse;
import com.moaft.domain.user.dto.ProfileVisibilityRequest;
import com.moaft.domain.user.service.UserService;
import com.moaft.global.response.ErrorResponse;
import com.moaft.global.response.PathVariableErrorResponse;
import com.moaft.global.security.jwt.RefreshTokenCookie;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @Operation(tags = "프로필", summary = "내 프로필 조회",
            description = "공개 여부와 관계없이 로그인한 사용자의 프로필, 관심 분야, 외부 링크와 공개 설정을 조회합니다.")
    @ApiResponse(responseCode = "200", description = "내 프로필 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "인증 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/v1/users/me")
    public MyProfileResponse getMyProfile(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return userService.getMyProfile(userId);
    }

    @Operation(tags = "프로필", summary = "제작자 프로필 조회",
            description = "공개된 프로필만 조회합니다. 본인의 비공개 프로필은 내 프로필 조회 API로 확인할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "제작자 프로필 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "사용자 ID가 정수 형식이 아님",
            content = @Content(schema = @Schema(implementation = PathVariableErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "사용자가 존재하지 않거나 프로필이 비공개임",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/api/v1/users/{userId}")
    public CreatorProfileResponse getCreatorProfile(
            @Parameter(description = "제작자 사용자 ID") @PathVariable("userId") Long userId
    ) {
        return userService.getCreatorProfile(userId);
    }

    @Operation(tags = "프로필", summary = "프로필 공개 설정 변경",
            description = "프로필 공개 여부만 변경합니다. 개별 기록의 공개 설정은 유지됩니다.")
    @ApiResponse(responseCode = "204", description = "프로필 공개 설정 변경 성공", content = @Content)
    @ApiResponse(responseCode = "400", description = "공개 여부가 누락되었거나 JSON 불리언이 아님",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "401", description = "인증 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "사용자를 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PatchMapping("/api/v1/users/me/visibility")
    public ResponseEntity<Void> changeProfileVisibility(
            @Parameter(hidden = true) @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ProfileVisibilityRequest request
    ) {
        userService.changeProfileVisibility(userId, request.isProfilePublic());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/user/withdraw")
    public ResponseEntity<Void> withdraw(@AuthenticationPrincipal Long userId) {
        userService.withdraw(userId);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, RefreshTokenCookie.delete().toString())
                .build();
    }
}
