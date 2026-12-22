package com.moaft.domain.user.repository;

import com.moaft.domain.user.entity.PolicyDocument;
import com.moaft.domain.user.entity.PolicyDocumentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PolicyDocumentRepositoryTest {

    @Autowired
    PolicyDocumentRepository policyDocumentRepository;

    @Test
    @DisplayName("종류별로 가장 나중에 등록한 버전만 조회한다")
    void findLatestOfEachType() {
        // given: SERVICE 두 버전, PRIVACY 한 버전
        PolicyDocument service10 = policyDocumentRepository.save(서비스약관("1.0"));
        PolicyDocument privacy10 = policyDocumentRepository.save(개인정보("1.0"));
        PolicyDocument service11 = policyDocumentRepository.save(서비스약관("1.1"));

        // when
        List<PolicyDocument> result = policyDocumentRepository.findLatestOfEachType();

        // then: 옛 버전(service10)은 빠짐
        assertThat(result)
                .extracting(PolicyDocument::getId)
                .containsExactlyInAnyOrder(service11.getId(), privacy10.getId())
                .doesNotContain(service10.getId());
    }

    @Test
    @DisplayName("약관이 하나도 없으면 빈 목록")
    void empty() {
        assertThat(policyDocumentRepository.findLatestOfEachType()).isEmpty();
    }

    private PolicyDocument 서비스약관(String version) {
        return PolicyDocument.create(PolicyDocumentType.SERVICE, "서비스 이용약관", version, "본문", true);
    }

    private PolicyDocument 개인정보(String version) {
        return PolicyDocument.create(PolicyDocumentType.PRIVACY, "개인정보 처리방침", version, "본문", true);
    }
}