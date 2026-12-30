package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.PolicyDocumentResponse;
import com.moaft.domain.user.entity.PolicyDocumentType;
import com.moaft.domain.user.service.AuthService;
import com.moaft.domain.user.service.PolicyDocumentService;
import com.moaft.domain.user.service.SignupService;
import com.moaft.domain.user.service.TokenPair;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import com.moaft.global.security.jwt.JwtProvider;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.oauth2.client.autoconfigure.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// 컨트롤러·예외 처리만 검증 (보안 필터는 SecurityConfig 쪽 책임이라 끈다)
@WebMvcTest(controllers = {AuthController.class, PolicyDocumentController.class},
        excludeAutoConfiguration = OAuth2ClientWebSecurityAutoConfiguration.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AuthControllerSignupTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean AuthService authService;
    @MockitoBean SignupService signupService;
    @MockitoBean PolicyDocumentService policyDocumentService;
    @MockitoBean JwtProvider jwtProvider;

    private static final String BODY = """
            {"username":"moaft_1","nickname":"모아프트","interests":["BRANDING"],"agreed_policy_document_ids":[1,2]}
            """;

    @Test
    @DisplayName("회원가입 성공: 201, access_token body, refresh 쿠키 설정, signup 쿠키 삭제")
    void signupSuccess() throws Exception {
        when(signupService.signup(eq("signup-token"), any())).thenReturn(new TokenPair("access", "refresh"));
        when(jwtProvider.getRefreshTokenExpiration()).thenReturn(Duration.ofDays(14));

        mockMvc.perform(post("/auth/signup")
                        .cookie(new Cookie("signup_token", "signup-token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.access_token").value("access"))
                .andExpect(header().stringValues("Set-Cookie", hasItems(
                        allOf(startsWith("refresh_token=refresh"), containsString("HttpOnly"),
                                containsString("Path=/auth")),
                        allOf(startsWith("signup_token=;"), containsString("Max-Age=0"),
                                containsString("Path=/auth")))));
    }

    @Test
    @DisplayName("요청 body가 snake_case로 매핑된다")
    void signupRequestMapping() throws Exception {
        when(signupService.signup(any(), any())).thenReturn(new TokenPair("access", "refresh"));
        when(jwtProvider.getRefreshTokenExpiration()).thenReturn(Duration.ofDays(14));

        mockMvc.perform(post("/auth/signup")
                        .cookie(new Cookie("signup_token", "signup-token"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated());

        verify(signupService).signup(eq("signup-token"), org.mockito.ArgumentMatchers.argThat(r ->
                r.username().equals("moaft_1")
                        && r.agreedPolicyDocumentIds().equals(List.of(1L, 2L))
                        && r.interests().size() == 1));
    }

    @Test
    @DisplayName("아이디 형식이 틀리면 INVALID_INPUT (서비스 호출 없음)")
    void signupInvalidUsername() throws Exception {
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("moaft_1", "MOAFT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
        verify(signupService, never()).signup(any(), any());
    }

    @Test
    @DisplayName("없는 관심 분야 값이면 INVALID_INPUT")
    void signupUnknownInterest() throws Exception {
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("BRANDING", "NOT_EXIST")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
    }

    @Test
    @DisplayName("서비스 에러는 ErrorCode 상태·코드로 응답 (DUPLICATE_USERNAME → 409)")
    void signupBusinessError() throws Exception {
        when(signupService.signup(any(), any())).thenThrow(new BusinessException(ErrorCode.DUPLICATE_USERNAME));

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(ErrorCode.DUPLICATE_USERNAME.getCode()));
    }

    @Test
    @DisplayName("agreed_policy_document_ids를 생략하면 INVALID_INPUT (빈 배열은 서비스로 넘어감)")
    void signupMissingAgreedPolicies() throws Exception {
        String withoutAgreed = """
                {"username":"moaft_1","nickname":"모아프트","interests":["BRANDING"]}
                """;
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(withoutAgreed))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.getCode()));
        verify(signupService, never()).signup(any(), any());

        when(signupService.signup(any(), any()))
                .thenThrow(new BusinessException(ErrorCode.REQUIRED_POLICY_NOT_AGREED));
        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("[1,2]", "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.REQUIRED_POLICY_NOT_AGREED.getCode()));
    }

    @Test
    @DisplayName("signup_token 오류는 401 INVALID_SIGNUP_TOKEN")
    void signupInvalidToken() throws Exception {
        when(signupService.signup(any(), any())).thenThrow(new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN));

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_SIGNUP_TOKEN.getCode()));
    }

    @Test
    @DisplayName("아이디 중복 확인: GET /auth/signup/username-check, signup_token 쿠키를 서비스로 넘긴다")
    void usernameCheck() throws Exception {
        when(signupService.isUsernameAvailable("signup-token", "moaft_1")).thenReturn(false);

        mockMvc.perform(get("/auth/signup/username-check")
                        .cookie(new Cookie("signup_token", "signup-token"))
                        .param("username", "moaft_1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    @DisplayName("아이디 중복 확인: 쿠키가 없으면 401 INVALID_SIGNUP_TOKEN")
    void usernameCheckWithoutToken() throws Exception {
        when(signupService.isUsernameAvailable(null, "moaft_1"))
                .thenThrow(new BusinessException(ErrorCode.INVALID_SIGNUP_TOKEN));

        mockMvc.perform(get("/auth/signup/username-check").param("username", "moaft_1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_SIGNUP_TOKEN.getCode()));
    }

    @Test
    @DisplayName("약관 목록: GET /auth/policy, {\"policies\": [...]} snake_case")
    void policyList() throws Exception {
        when(policyDocumentService.getCurrentPolicies()).thenReturn(List.of(
                new PolicyDocumentResponse(1L, PolicyDocumentType.SERVICE, "이용약관", "1.0", "내용", true)));

        mockMvc.perform(get("/auth/policy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.policies[0].policy_document_id").value(1))
                .andExpect(jsonPath("$.policies[0].document_type").value("SERVICE"))
                .andExpect(jsonPath("$.policies[0].title").value("이용약관"))
                .andExpect(jsonPath("$.policies[0].version").value("1.0"))
                .andExpect(jsonPath("$.policies[0].content").value("내용"))
                .andExpect(jsonPath("$.policies[0].is_required").value(true));
    }
}
