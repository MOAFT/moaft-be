package com.moaft.domain.record.service;


import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.material.repository.RecordMaterialRepository;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.record.repository.RecordRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.aspectj.weaver.NewFieldTypeMunger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class RecordService {
    private final UserRepository userRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final RecordRepository recordRepository;
    private final RecordMaterialRepository recordMaterialRepository;

    @Transactional
    public RecordDto.CreateResponseDto createProductionRecord(Long userId, RecordDto.CreateProductionRequestDto request) {
        // TODO: 기록 생성 구현
        //  1. 사용자 조회
        User user = userRepository.findById(userId).orElseThrow(
                () -> new BusinessException(ErrorCode.USER_NOT_FOUND)
        );
        RecordDto.MaterialRequestDto finalResult = request.finalResult();
        List<RecordDto.MaterialRequestDto> aiInputs = request.aiInputs() == null ? List.of() : request.aiInputs();

        //  2. 파일 자료(media_asset_id) 소유권·업로드 완료 여부 확인
        List<RecordDto.MaterialRequestDto> allMaterials = new ArrayList<>(aiInputs);
        if (finalResult != null) {
            allMaterials.add(finalResult);
        }
        Map<Long, MediaAsset> mediaAssets = getUploadedMediaAssets(userId, allMaterials);

        //  3. Record 생성 (DRAFT, 비공개, 복제 비허용, share_key 발급)
        Record record = Record.createProductionDraftRecord(user, request);
        recordRepository.save(record);

        //  4. RecordMaterial 저장 (FINAL_OUTPUT, AI_INPUT)
        List<RecordMaterial> recordMaterials = new ArrayList<>();
        if (finalResult != null) {
            recordMaterials.add(toRecordMaterial(record, finalResult, MaterialRole.FINAL_OUTPUT, 0, mediaAssets));
        }
        for (int i = 0; i < aiInputs.size(); i++) {
            recordMaterials.add(toRecordMaterial(record, aiInputs.get(i), MaterialRole.AI_INPUT, i, mediaAssets));
        }
        recordMaterialRepository.saveAll(recordMaterials);

        return new RecordDto.CreateResponseDto(
                record.getId(), record.getShareKey(), record.getCreatedAt()
        );
    }

    /**
     * 파일 자료의 media_asset_id를 한 번에 조회하고
     * 존재 여부, 소유권, 업로드 완료 여부를 확인한다.
     */
    private Map<Long, MediaAsset> getUploadedMediaAssets(Long userId, List<RecordDto.MaterialRequestDto> materials) {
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
            if (!mediaAsset.getUploadedBy().getId().equals(userId)) {
                throw new BusinessException(ErrorCode.MEDIA_ASSET_ACCESS_DENIED);
            }
            if (mediaAsset.getUploadStatus() != UploadStatus.UPLOADED) {
                throw new BusinessException(ErrorCode.MEDIA_ASSET_NOT_UPLOADED);
            }
        }
        return mediaAssets;
    }
    private RecordMaterial toRecordMaterial(Record record, RecordDto.MaterialRequestDto material,
                                            MaterialRole role, int displayOrder,
                                            Map<Long, MediaAsset> mediaAssets) {
        RecordMaterial.RecordMaterialBuilder builder = RecordMaterial.builder()
                .record(record)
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

}
