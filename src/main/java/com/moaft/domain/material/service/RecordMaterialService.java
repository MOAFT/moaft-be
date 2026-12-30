package com.moaft.domain.material.service;

import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.MaterialRole;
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
     * 기록의 자료 중 지정한 역할의 자료만 지우고 새 자료로 바꾼다.
     * - 정리하기 임시저장은 FINAL_OUTPUT·AI_INPUT만, 편집하기는 INTERMEDIATE_OUTPUT만 바꾸는 식으로 사용
     */
    @Transactional
    public void replaceMaterials(Record record, List<MaterialRole> roles, List<RecordMaterial> newMaterials) {
        recordMaterialRepository.deleteByRecordAndMaterialRoleIn(record, roles);
        recordMaterialRepository.saveAll(newMaterials);
    }
}
