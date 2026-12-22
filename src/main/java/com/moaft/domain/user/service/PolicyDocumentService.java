package com.moaft.domain.user.service;

import com.moaft.domain.user.dto.PolicyDocumentResponse;
import com.moaft.domain.user.entity.PolicyDocument;
import com.moaft.domain.user.repository.PolicyDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PolicyDocumentService {

    private final PolicyDocumentRepository policyDocumentRepository;

    // 종류별 최신 버전, enum 선언 순서(SERVICE → PRIVACY)로 정렬
    @Transactional(readOnly = true)
    public List<PolicyDocumentResponse> getCurrentPolicies() {
        return policyDocumentRepository.findLatestOfEachType().stream()
                .sorted(Comparator.comparing(PolicyDocument::getDocumentType))
                .map(PolicyDocumentResponse::from)
                .toList();
    }
}
