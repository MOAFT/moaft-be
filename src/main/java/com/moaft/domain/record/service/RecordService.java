package com.moaft.domain.record.service;


import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.UploadStatus;
import com.moaft.domain.material.repository.MediaAssetRepository;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.record.repository.RecordRepository;
import com.moaft.domain.user.entity.User;
import com.moaft.domain.user.repository.UserRepository;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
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
    @Transactional
    public RecordDto.CreateResponseDto createRecord(Long userId, RecordDto.CreateRequestDto request) {
        // TODO: 기록 생성 구현
        //  1. 사용자 조회
        User user = userRepository.findById(userId).orElseThrow(
                () -> new BusinessException(ErrorCode.USER_NOT_FOUND)
        );
        //  2. 파일 자료(media_asset_id) 소유권·업로드 완료 여부 확인
        //  3. 변화 과정이면 참조 기록 소유권·유형(PRODUCTION) 확인
        Map<Long, MediaAsset> mediaAssets = getUploadedMediaAssets(userId, request);


        //  4. Record 생성 (DRAFT, 비공개, 복제 비허용, share_key 발급)
        Record record = Record.createDraftRecord(user, request);
        recordRepository.save(record);
        //  5. RecordMaterial 저장 (AI_INPUT, FINAL_OUTPUT, VARIATION_OUTPUT)
        List<MaterialToSave> materials = prepareMaterials(userId, request);
        for (MaterialToSave material : materials) {
            RecordMaterial recordMaterial = RecordMaterial.create(material);
        }
        //  6. 변화 과정이면 결과물마다 VariationItem 생성, RecordReference 저장
        throw new UnsupportedOperationException("기록 생성은 아직 구현되지 않았습니다.");
    }
    // 저장 준비가 끝난 자료 하나 (파일이면 mediaAsset이 있고, 텍스트·링크면 null)
    private record MaterialToSave(
            RecordDto.MaterialRequestDto material,
            MaterialRole role,
            int displayOrder,
            MediaAsset mediaAsset
    ) {}
    private List<MaterialToSave> prepareMaterials(Long userId, RecordDto.CreateRequestDto request) {
        // 1. 요청의 모든 자료에 용도와 순서를 붙인다 (텍스트·링크 포함)
        List<MaterialToSave> materials = new ArrayList<>();
        if (request.finalResult() != null) {
            materials.add(new MaterialToSave(request.finalResult(), MaterialRole.FINAL_OUTPUT, 0, null));
        }
        addMaterials(materials, request.aiInputs(), MaterialRole.AI_INPUT);
        addMaterials(materials, request.variationMaterials(), MaterialRole.VARIATION_OUTPUT);

        // 2. 파일만 한 번에 조회·검증한다 (앞에서 본 getUploadedMediaAssets)
        Map<Long, MediaAsset> mediaAssets = getUploadedMediaAssets(userId, request);

        // 3. 파일 자료에는 검증된 엔티티를 붙인다
        return materials.stream()
                .map(m -> m.material().mediaAssetId() == null
                        ? m                                                    // 텍스트·링크: 그대로
                        : new MaterialToSave(m.material(), m.role(), m.displayOrder(),
                        mediaAssets.get(m.material().mediaAssetId())))  // 파일: 엔티티 연결
                .toList();
    }

    private void addMaterials(List<MaterialToSave> result, List<RecordDto.MaterialRequestDto> materials, MaterialRole role) {
        if (materials == null) {
            return;
        }
        for (int i = 0; i < materials.size(); i++) {
            result.add(new MaterialToSave(materials.get(i), role, i, null));
        }
    }
    // 요청에 들어 있는 파일 자료를 한 번에 검증하고, 이후 RecordMaterial 생성에 쓸 수 있게 돌려준다.
    private Map<Long, MediaAsset> getUploadedMediaAssets(Long userId, RecordDto.CreateRequestDto request) {
        List<Long> mediaAssetIds = Stream.of(
                        Stream.ofNullable(request.finalResult()),
                        streamOf(request.aiInputs()),
                        streamOf(request.variationMaterials()))
                .flatMap(Function.identity())
                .map(RecordDto.MaterialRequestDto::mediaAssetId)
                .filter(Objects::nonNull)          // 텍스트·링크 제외
                .distinct()
                .toList();

        if (mediaAssetIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, MediaAsset> mediaAssets = mediaAssetRepository.findAllById(mediaAssetIds).stream()
                .collect(Collectors.toMap(MediaAsset::getId, Function.identity()));

        for (Long id : mediaAssetIds) {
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

    private static <T> Stream<T> streamOf(List<T> list) {
        return list == null ? Stream.empty() : list.stream();
    }
}
