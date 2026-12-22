package com.moaft.domain.user.dto;

import com.moaft.domain.user.entity.PolicyDocument;
import com.moaft.domain.user.entity.PolicyDocumentType;

public record PolicyDocumentResponse(
        Long policyDocumentId,
        PolicyDocumentType documentType,
        String title,
        String version,
        String content,
        boolean isRequired
) {
    public static PolicyDocumentResponse from(PolicyDocument document) {
        return new PolicyDocumentResponse(
                document.getId(),
                document.getDocumentType(),
                document.getTitle(),
                document.getVersion(),
                document.getContent(),
                Boolean.TRUE.equals(document.getIsRequired())
        );
    }
}
