package com.moaft.domain.material.service;

import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.material.repository.RecordMaterialRepository;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.entity.VariationItem;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.domain.record.repository.RecordRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class RecordMaterialService {
    private final RecordRepository recordRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final RecordMaterialRepository recordMaterialRepository;

    /**
     * 본인 기록이고 기대한 유형인지 확인한 뒤 기록을 반환한다.
     */
    public Record getOwnedRecord(Long userId, Long recordId, RecordType recordType) {
        Record record = recordRepository.findById(recordId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RECORD_NOT_FOUND));
        if (!record.getUser().getId().equals(userId)) {
            throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
        }
        if (record.getRecordType() != recordType) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return record;
    }

    /**
     * 파일 자료의 media_asset_id를 한 번에 조회하고
     * 존재 여부, 소유권, 업로드 완료 여부를 확인한다.
     */
    public Map<Long, MediaAsset> getUploadedMediaAssets(Long userId, List<RecordDto.MaterialRequestDto> materials) {
        // MediaAsset Id 리스트 추출
        List<Long> ids = materials.stream()
                .map(RecordDto.MaterialRequestDto::mediaAssetId)
                .filter(Objects::nonNull)      // 텍스트·링크는 제외
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }

        Map<Long, MediaAsset> mediaAssets = mediaAssetRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(MediaAsset::getId, Function.identity()));

        for (Long id : ids) {
            MediaAsset mediaAsset = mediaAssets.get(id);
            if (mediaAsset == null) {
                throw new BusinessException(ErrorCode.MEDIA_ASSET_NOT_FOUND);
            }
            User user = mediaAsset.getUploadedBy();
            if (user == null || !user.getId().equals(userId)) {
                throw new BusinessException(ErrorCode.MEDIA_ASSET_ACCESS_DENIED);
            }
            if (mediaAsset.getUploadStatus() != UploadStatus.UPLOADED) {
                throw new BusinessException(ErrorCode.MEDIA_ASSET_NOT_UPLOADED);
            }
        }
        return mediaAssets;
    }

    // 기록에만 붙는 자료 (FINAL_OUTPUT, AI_INPUT)
    public RecordMaterial toRecordMaterial(Record record, RecordDto.MaterialRequestDto material,
                                           MaterialRole role, int displayOrder,
                                           Map<Long, MediaAsset> mediaAssets) {
        return build(record, null, material, role, displayOrder, mediaAssets);
    }
    // 변화 항목에 붙는 결과물 (VARIATION_OUTPUT)
    public RecordMaterial toVariationMaterial(Record record, VariationItem variationItem,
                                              RecordDto.MaterialRequestDto material,
                                              Map<Long, MediaAsset> mediaAssets) {
        return build(record, variationItem, material, MaterialRole.VARIATION_OUTPUT, 0, mediaAssets);
    }

    // 실제 생성 로직은 한 곳에만
    private RecordMaterial build(Record record, VariationItem variationItem,
                                 RecordDto.MaterialRequestDto material,
                                 MaterialRole role, int displayOrder,
                                 Map<Long, MediaAsset> mediaAssets) {
        RecordMaterial.RecordMaterialBuilder builder = RecordMaterial.builder()
                .record(record)
                .variationItem(variationItem)
                .materialType(material.materialType())
                .materialRole(role)
                .displayOrder(displayOrder);

        switch (material.materialType()) {
            case IMAGE, VIDEO, FILE -> builder.mediaAsset(mediaAssets.get(material.mediaAssetId()));
            case TEXT -> builder.textContent(material.textContent());
            case LINK -> builder.externalUrl(material.externalUrl());
        }
        return builder.build();
    }
    /**
     * 기록의 자료 중 지정한 역할의 자료를 요청 상태(targets)와 같게 맞춘다. 바뀐 것만 반영한다.
     * - 같은 자료가 이미 있으면 그대로 두고 display_order만 맞춘다. (record_material.id 유지)
     * - 요청에만 있는 자료는 새로 저장하고, DB에만 있는 자료는 삭제한다.
     * - 같은 자료 기준: 역할 + 연결 대상(변화 항목·작업 단계) + 자료 유형 + 파일 ID·텍스트·링크
     * - MediaAsset·S3 파일은 건드리지 않는다. (연결이 끊긴 파일은 정리 배치에서 처리)
     * - 정리하기 임시저장은 FINAL_OUTPUT·AI_INPUT만, 편집하기는 INTERMEDIATE_OUTPUT만 맞추는 식으로 사용
     */
    @Transactional
    public void syncMaterials(Record record, List<MaterialRole> roles, List<RecordMaterial> targets) {
        // 기존 자료를 기준 값별로 묶는다. 같은 자료가 여러 개일 수 있어 큐로 보관
        Map<MaterialKey, Deque<RecordMaterial>> existing = new HashMap<>();
        for (RecordMaterial material : recordMaterialRepository.findByRecordAndMaterialRoleIn(record, roles)) {
            existing.computeIfAbsent(MaterialKey.of(material), key -> new ArrayDeque<>()).add(material);
        }

        List<RecordMaterial> toSave = new ArrayList<>();
        for (RecordMaterial target : targets) {
            Deque<RecordMaterial> same = existing.get(MaterialKey.of(target));
            if (same != null && !same.isEmpty()) {
                same.poll().changeDisplayOrder(target.getDisplayOrder());   // 남김 (더티 체킹으로 UPDATE)
            } else {
                toSave.add(target);                                          // 새로 추가
            }
        }

        // 요청에서 빠진 자료만 남아 있음
        List<RecordMaterial> toDelete = existing.values().stream()
                .flatMap(Deque::stream)
                .toList();

        recordMaterialRepository.deleteAll(toDelete);
        recordMaterialRepository.saveAll(toSave);
    }

    /**
     * 같은 자료인지 판단하는 기준 값
     * - 연결 대상은 id로 비교한다. 아직 저장 전인 새 변화 항목은 id가 null이라 기존 자료와 겹치지 않는다.
     */
    private record MaterialKey(MaterialRole role, Long variationItemId, Long productionStepId,
                               MaterialType type, Long mediaAssetId, String textContent, String externalUrl) {

        static MaterialKey of(RecordMaterial material) {
            return new MaterialKey(
                    material.getMaterialRole(),
                    material.getVariationItem() == null ? null : material.getVariationItem().getId(),
                    material.getProductionStep() == null ? null : material.getProductionStep().getId(),
                    material.getMaterialType(),
                    material.getMediaAsset() == null ? null : material.getMediaAsset().getId(),
                    material.getTextContent(),
                    material.getExternalUrl()
            );
        }
    }
}
