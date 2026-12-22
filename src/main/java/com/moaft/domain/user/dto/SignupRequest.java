package com.moaft.domain.user.dto;

import com.moaft.domain.user.entity.Interest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record SignupRequest(
        @NotNull
        @Pattern(regexp = UsernameRule.REGEX)
        String username,

        // 앞뒤 공백 제거 후 2~10자인지는 SignupService에서 확인
        @NotBlank
        String nickname,

        // 선택. null이면 빈 목록, 중복은 제거하고 5개까지 (6개 이상이면 C001)
        List<@NotNull Interest> interests,

        // 동의한 약관 문서 id. 생략하면 C001, 빈 배열은 통과 후 필수 약관 검사에서 A017
        @NotNull
        List<@NotNull Long> agreedPolicyDocumentIds
) {
}
