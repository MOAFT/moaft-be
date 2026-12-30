package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.repository.AiAnalysisJobRepository;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.entity.ProductionStep;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.entity.RecordReference;
import com.moaft.domain.record.enums.RecordStatus;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.EnumSet;
import java.util.List;

@Service
public class AiAnalysisRecordSubmissionService {

    private final EntityManager entityManager;
    private final AiAnalysisJobRepository repository;
    private final AiAnalysisJobService jobs;
    private final ObjectMapper objectMapper;

    public AiAnalysisRecordSubmissionService(EntityManager entityManager, AiAnalysisJobRepository repository,
                                             AiAnalysisJobService jobs, ObjectMapper objectMapper) {
        this.entityManager = entityManager;
        this.repository = repository;
        this.jobs = jobs;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AiAnalysisJobService.JobStatus submit(Long recordId, Long userId) {
        // 같은 초안에 대한 접수 요청을 직렬화한다.
        Record record = entityManager.find(Record.class, recordId, LockModeType.PESSIMISTIC_WRITE);
        if (record == null) {
            throw new BusinessException(ErrorCode.RECORD_NOT_FOUND);
        }
        if (!record.getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
        }
        if (record.getStatus() != RecordStatus.DRAFT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        jobs.requireNoActiveJob(recordId);
        return jobs.createJob(record.getUser(), record, buildRequest(record, userId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AiAnalysisJobService.JobStatus retry(Long analysisId, Long userId) {
        // 새 작업 접수와 같은 순서로 잠가 동일 초안의 중복 실행을 막는다.
        repository.findRecordIdForOwner(analysisId, userId)
                .ifPresent(recordId -> entityManager.find(Record.class, recordId, LockModeType.PESSIMISTIC_WRITE));
        return jobs.retryJob(analysisId, userId, record -> buildRequest(record, userId));
    }

    private AiAnalysisDto.Request buildRequest(Record record, Long userId) {
        Long recordId = record.getId();
        List<RecordMaterial> savedMaterials = entityManager.createQuery("""
                select material from RecordMaterial material
                left join fetch material.mediaAsset
                where material.record.id = :recordId and material.materialRole in :roles
                order by material.displayOrder, material.id
                """, RecordMaterial.class)
                .setParameter("recordId", recordId)
                .setParameter("roles", EnumSet.of(MaterialRole.AI_INPUT, MaterialRole.FINAL_OUTPUT))
                .getResultList();
        List<AiAnalysisDto.Material> materials = savedMaterials.stream()
                .filter(material -> material.getMaterialRole() == MaterialRole.AI_INPUT)
                .map(material -> new AiAnalysisDto.Material(
                        MaterialType.valueOf(material.getMaterialType().name()), contentOf(material)))
                .filter(material -> StringUtils.hasText(material.content()))
                .toList();
        AiAnalysisDto.ReferenceRecord reference = record.getRecordType() == RecordType.VARIATION
                ? findReference(recordId, userId) : null;
        if (materials.isEmpty() && reference == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        String finalResult = savedMaterials.stream()
                .filter(material -> material.getMaterialRole() == MaterialRole.FINAL_OUTPUT)
                .map(AiAnalysisRecordSubmissionService::contentOf)
                .filter(StringUtils::hasText)
                .findFirst()
                .orElse(null);
        return new AiAnalysisDto.Request(
                RecordType.valueOf(record.getRecordType().name()),
                record.getResultType() == null ? null : record.getResultType().name(),
                record.getCategory() == null ? null : record.getCategory().getDisplayName(),
                record.getDescription(), materials, finalResult, reference);
    }

    private AiAnalysisDto.ReferenceRecord findReference(Long recordId, Long userId) {
        var reference = entityManager.createQuery("""
                select reference from RecordReference reference
                left join fetch reference.sourceRecord
                where reference.targetRecord.id = :recordId
                order by reference.referencedAt desc, reference.id desc
                """, RecordReference.class)
                .setParameter("recordId", recordId)
                .setMaxResults(1)
                .getResultList()
                .stream().findFirst().orElse(null);
        if (reference == null) {
            return null;
        }
        Record source = reference.getSourceRecord();
        if (source != null && (source.getRecordType() != RecordType.PRODUCTION
                || !(source.getUser().getId().equals(userId)
                     || (source.getStatus() == RecordStatus.PUBLISHED && Boolean.TRUE.equals(source.getIsPublic()))))) {
            return null;
        }
        if (StringUtils.hasText(reference.getSnapshotData())) {
            try {
                var snapshot = objectMapper.readValue(reference.getSnapshotData(), AiAnalysisDto.ReferenceRecord.class);
                if (snapshot != null && (StringUtils.hasText(snapshot.title())
                        || (snapshot.steps() != null && !snapshot.steps().isEmpty()))) {
                    return snapshot;
                }
            } catch (JacksonException ignored) {
                // 이전 형식의 스냅샷은 접근 가능한 원본 기록에서 다시 읽는다.
            }
        }
        if (source == null) {
            return null;
        }
        List<AiAnalysisDto.ReferenceStep> steps = entityManager.createQuery("""
                select step from ProductionStep step where step.record.id = :recordId
                order by step.stepOrder, step.id
                """, ProductionStep.class)
                .setParameter("recordId", source.getId())
                .getResultList()
                .stream()
                .map(step -> new AiAnalysisDto.ReferenceStep(step.getName(), findPrompts(step.getId()),
                        findStepResults(source.getId(), step.getId())))
                .toList();
        return StringUtils.hasText(source.getTitle()) || !steps.isEmpty()
                ? new AiAnalysisDto.ReferenceRecord(source.getTitle(), steps) : null;
    }

    private List<String> findPrompts(Long stepId) {
        return entityManager.createQuery("""
                select prompt.content from Prompt prompt
                where prompt.productionStep.id = :stepId and prompt.content is not null
                order by prompt.promptOrder, prompt.id
                """, String.class)
                .setParameter("stepId", stepId)
                .getResultList();
    }

    private List<String> findStepResults(Long recordId, Long stepId) {
        return entityManager.createQuery("""
                select material from RecordMaterial material
                left join fetch material.mediaAsset
                where material.record.id = :recordId and material.productionStep.id = :stepId
                    and material.materialRole in :roles
                order by material.displayOrder, material.id
                """, RecordMaterial.class)
                .setParameter("recordId", recordId)
                .setParameter("stepId", stepId)
                .setParameter("roles", EnumSet.of(MaterialRole.INTERMEDIATE_OUTPUT, MaterialRole.FINAL_OUTPUT))
                .getResultList()
                .stream()
                .map(AiAnalysisRecordSubmissionService::contentOf)
                .filter(StringUtils::hasText)
                .toList();
    }

    private static String contentOf(RecordMaterial material) {
        if (StringUtils.hasText(material.getTextContent())) {
            return material.getTextContent();
        }
        if (StringUtils.hasText(material.getExternalUrl())) {
            return material.getExternalUrl();
        }
        return material.getMediaAsset() == null ? null : material.getMediaAsset().getOriginalFileName();
    }
}
