package com.moaft.domain.user.controller;

import com.moaft.domain.user.dto.PolicyListResponse;
import com.moaft.domain.user.service.PolicyDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 회원가입 화면에서 비로그인 상태로 부르므로 /auth 아래에 둔다 (SecurityConfig permitAll)
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class PolicyDocumentController {

    private final PolicyDocumentService policyDocumentService;

    @GetMapping("/policy")
    public ResponseEntity<PolicyListResponse> getPolicies() {
        return ResponseEntity.ok(new PolicyListResponse(policyDocumentService.getCurrentPolicies()));
    }
}
