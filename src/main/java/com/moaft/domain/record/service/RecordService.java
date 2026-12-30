package com.moaft.domain.record.service;


import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.material.repository.RecordMaterialRepository;

import com.moaft.domain.record.dto.ProductionRecordDto;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.dto.VariationRecordDto;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.record.entity.RecordReference;
import com.moaft.domain.record.entity.VariationItem;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.domain.record.repository.RecordReferenceRepository;
import com.moaft.domain.record.repository.RecordRepository;
import com.moaft.domain.record.repository.VariationItemRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.moaft.domain.record.dto.RecordDto.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class RecordService {
    private final UserRepository userRepository;
    private final MediaAssetRepository mediaAssetRepository;
    private final RecordRepository recordRepository;
    private final RecordMaterialRepository recordMaterialRepository;
    private final VariationItemRepository variationItemRepository;
    private final RecordReferenceRepository recordReferenceRepository;

    @Transactional
    public RecordDto.CreateResponseDto createProductionRecord(Long userId, ProductionRecordDto.SetUpProductionRequest request) {
        // TODO: 기록 생성 구현
        //  1. 사용자 조회
        User user = userRepository.findById(userId).orElseThrow(
                () -> new BusinessException(ErrorCode.USER_NOT_FOUND)
        );
        MaterialRequestDto finalResult = request.finalResult();
        List<MaterialRequestDto> aiInputs = request.aiInputs() == null ? List.of() : request.aiInputs();

        //  2. 파일 자료(media_asset_id) 소유권·업로드 완료 여부 확인
        List<MaterialRequestDto> allMaterials = new ArrayList<>(aiInputs);
        if (finalResult != null) {
            allMaterials.add(finalResult);
        }
        Map<Long, MediaAsset> mediaAssets = getUploadedMediaAssets(userId, allMaterials);

        //  3. Record 생성 (DRAFT, 비공개, 복제 비허용, share_key 발급)
        Record record = Record.createDraftRecord(user, RecordType.PRODUCTION, request);
        recordRepository.save(record);

        //  4. RecordMaterial 저장 (FINAL_OUTPUT, AI_INPUT)
        List<RecordMaterial> recordMaterials = new ArrayList<>();
        if (finalResult != null) {
            recordMaterials.add(toRecordMaterial(record, null, finalResult, MaterialRole.FINAL_OUTPUT, 0, mediaAssets));
        }
        for (int i = 0; i < aiInputs.size(); i++) {
            recordMaterials.add(toRecordMaterial(record, null, aiInputs.get(i), MaterialRole.AI_INPUT, i, mediaAssets));
        }
        recordMaterialRepository.saveAll(recordMaterials);

        return new RecordDto.CreateResponseDto(
                record.getId(), record.getShareKey(), record.getCreatedAt()
        );
    }

    @Transactional
    public RecordDto.CreateResponseDto createVariationRecord(Long userId, VariationRecordDto.SetUpVariationRequest request) {
        // 1. 사용자 조회
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        // 셋 다 안 보낼 수 있음 (첫 화면 임시저장)
        List<RecordDto.MaterialRequestDto> variationMaterials = nullToEmpty(request.variationMaterials());
        List<RecordDto.MaterialRequestDto> aiInputs = nullToEmpty(request.aiInputs());
        List<Long> referencedRecordIds = nullToEmpty(request.referencedRecordIds());

        // 2. 파일 자료 소유권·업로드 완료 여부 확인 (한 번에 조회)
        List<RecordDto.MaterialRequestDto> allMaterials = new ArrayList<>(variationMaterials);
        allMaterials.addAll(aiInputs);
        Map<Long, MediaAsset> mediaAssets = getUploadedMediaAssets(userId, allMaterials);

        // 3. 참조 기록 확인 (존재, 본인 기록, 제작 과정)
        List<Record> referencedRecords = getReferencedRecords(userId, referencedRecordIds);

        // 4. Record 생성 (VARIATION, DRAFT, 비공개, 복제 비허용, share_key 발급)
        Record record = recordRepository.save(Record.createDraftRecord(user, RecordType.VARIATION, request));

        // 5. 결과물마다 빈 VariationItem 생성 (variation_order = 배열 순서)
        List<VariationItem> variationItems = new ArrayList<>();
        for (int i = 0; i < variationMaterials.size(); i++) {
            variationItems.add(VariationItem.builder()
                    .record(record)
                    .variationOrder(i)
                    .build());
        }
        variationItemRepository.saveAll(variationItems);

        // 6. RecordMaterial 저장 (VARIATION_OUTPUT은 각 VariationItem에 연결, AI_INPUT)
        List<RecordMaterial> recordMaterials = new ArrayList<>();
        for (int i = 0; i < variationMaterials.size(); i++) {
            recordMaterials.add(toRecordMaterial(record, variationItems.get(i), variationMaterials.get(i),
                    MaterialRole.VARIATION_OUTPUT, 0, mediaAssets));
        }
        for (int i = 0; i < aiInputs.size(); i++) {
            recordMaterials.add(toRecordMaterial(record, null, aiInputs.get(i),
                    MaterialRole.AI_INPUT, i, mediaAssets));
        }
        recordMaterialRepository.saveAll(recordMaterials);

        // 7. 참조 기록 저장
        // TODO: 참조 시점의 단계·프롬프트·결과물을 snapshot_data(JSON)로 복사 (형식 미정)
        List<RecordReference> references = referencedRecords.stream()
                .map(source -> RecordReference.builder()
                        .targetRecord(record)
                        .sourceRecord(source)
                        .build())
                .toList();
        recordReferenceRepository.saveAll(references);

        return new RecordDto.CreateResponseDto(record.getId(), record.getShareKey(), record.getCreatedAt());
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


    private RecordMaterial toRecordMaterial(Record record, VariationItem variationItem,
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
     * 참조 기록을 한 번에 조회하고 존재 여부, 소유권, 기록 유형을 확인한다.
     */
    private List<Record> getReferencedRecords(Long userId, List<Long> recordIds) {
        if (recordIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Record> records = recordRepository.findAllById(recordIds).stream()
                .collect(Collectors.toMap(Record::getId, Function.identity()));

        List<Record> result = new ArrayList<>();
        for (Long id : recordIds) {
            Record record = records.get(id);
            if (record == null) {
                throw new BusinessException(ErrorCode.RECORD_NOT_FOUND);
            }
            if (!record.getUser().getId().equals(userId)) {
                throw new BusinessException(ErrorCode.RECORD_ACCESS_DENIED);
            }
            if (record.getRecordType() != RecordType.PRODUCTION) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
            result.add(record);   // 요청 순서 유지
        }
        return result;
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
