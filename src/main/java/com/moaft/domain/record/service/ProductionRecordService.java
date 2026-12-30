package com.moaft.domain.record.service;

import com.moaft.domain.material.entity.MediaAsset;
import com.moaft.domain.material.entity.RecordMaterial;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.repository.RecordMaterialRepository;
import com.moaft.domain.material.service.RecordMaterialService;
import com.moaft.domain.record.dto.ProductionRecordDto;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.enums.RecordType;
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

@RequiredArgsConstructor
@Transactional(readOnly = true)
@Service
public class ProductionRecordService {
    private static final List<MaterialRole> SETUP_ROLES = List.of(MaterialRole.FINAL_OUTPUT, MaterialRole.AI_INPUT);

    private final UserRepository userRepository;
    private final RecordRepository recordRepository;
    private final RecordMaterialRepository recordMaterialRepository;
    private final RecordMaterialService recordMaterialService;

    @Transactional
    public RecordDto.CreateResponseDto createProductionRecord(Long userId, ProductionRecordDto.SetUpProductionRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        Map<Long, MediaAsset> mediaAssets = recordMaterialService.getUploadedMediaAssets(userId, setupMaterials(request.finalResult(), request.aiInputs()));

        Record record = recordRepository.save(Record.createDraftRecord(user, RecordType.PRODUCTION, request));
        recordMaterialRepository.saveAll(toSetupMaterials(record, request.finalResult(), request.aiInputs(), mediaAssets));

        return RecordDto.CreateResponseDto.from(record);
    }

    /**
     * 제작과정 기록 정리하기 임시저장
     * - title, result_type, 최종 결과물, AI 자료만 덮어쓴다. 단계·프롬프트·태그는 그대로 둔다.
     */
    @Transactional
    public RecordDto.SaveResponseDto saveProductionSetup(Long userId, Long recordId, ProductionRecordDto.SaveSetupProductionRequestDto request) {
        Record record = recordMaterialService.getOwnedRecord(userId, recordId, RecordType.PRODUCTION);
        Map<Long, MediaAsset> mediaAssets = recordMaterialService.getUploadedMediaAssets(userId, setupMaterials(request.finalResult(), request.aiInputs()));

        record.updateSetup(request);
        recordMaterialService.replaceMaterials(record, SETUP_ROLES,
                toSetupMaterials(record, request.finalResult(), request.aiInputs(), mediaAssets));

        recordRepository.flush();   // @LastModifiedDate(updatedAt)를 채우기 위해 먼저 반영
        return RecordDto.SaveResponseDto.from(record);
    }

    // 정리하기 화면의 파일 검증 대상: 최종 결과물 + AI 자료
    private List<RecordDto.MaterialRequestDto> setupMaterials(RecordDto.MaterialRequestDto finalResult,
                                                              List<RecordDto.MaterialRequestDto> aiInputs) {
        List<RecordDto.MaterialRequestDto> materials = new ArrayList<>(nullToEmpty(aiInputs));
        if (finalResult != null) {
            materials.add(finalResult);
        }
        return materials;
    }

    // 최종 결과물(FINAL_OUTPUT, 0번) + AI 자료(AI_INPUT, 배열 순서)
    private List<RecordMaterial> toSetupMaterials(Record record, RecordDto.MaterialRequestDto finalResult,
                                                  List<RecordDto.MaterialRequestDto> aiInputs,
                                                  Map<Long, MediaAsset> mediaAssets) {
        List<RecordMaterial> result = new ArrayList<>();
        if (finalResult != null) {
            result.add(recordMaterialService.toRecordMaterial(record, finalResult, MaterialRole.FINAL_OUTPUT, 0, mediaAssets));
        }
        List<RecordDto.MaterialRequestDto> inputs = nullToEmpty(aiInputs);
        for (int i = 0; i < inputs.size(); i++) {
            result.add(recordMaterialService.toRecordMaterial(record, inputs.get(i), MaterialRole.AI_INPUT, i, mediaAssets));
        }
        return result;
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}
