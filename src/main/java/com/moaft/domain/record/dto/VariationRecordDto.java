package com.moaft.domain.record.dto;

import com.moaft.domain.material.enums.MaterialType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import com.moaft.domain.record.dto.RecordDto.SetupRequest;
import com.moaft.domain.record.dto.RecordDto.MaterialRequestDto;

import java.time.LocalDateTime;
import java.util.List;

public class VariationRecordDto {
    /**
     * 생성모음 기록 생성 요청 (POST /records/variation)
     * - 기록이 아직 없을 때 한 번 호출: [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]
     * - 필수: 결과물 유형, 결과물 2~10개 ([시작하기] 조건). 그 밖의 발행 조건은 기록 발행 API에서 검증한다.
     */
    public record SetUpVariationRequest(
            @Size(max = 50)
            String title,

            // 필수
            @NotNull
            MaterialType resultType,

            @Size(max = 40)
            String aiContextSummary,

            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 필수. 업로드 결과물 2~10개 (배열 순서 = 변화 순서)
            @NotNull
            @Size(min = 2, max = 10)
            List<@NotNull @Valid MaterialRequestDto> variationMaterials,

            // 본인이 작성한 제작 과정 기록 (소유권·유형은 서비스에서 확인)
            List<@NotNull @Positive Long> referencedRecordIds
    ) implements SetupRequest {

        @AssertTrue(message = "모든 결과물은 결과물 유형과 같은 유형이어야 합니다.")
        public boolean isVariationMaterialsTypeMatched() {
            if (resultType == null || variationMaterials == null) {
                return true;
            }
            return variationMaterials.stream()
                    .filter(material -> material != null && material.materialType() != null)
                    .allMatch(material -> material.materialType() == resultType);
        }

        @AssertTrue(message = "참조 기록은 중복될 수 없습니다.")
        public boolean isReferencedRecordIdsUnique() {
            return RecordDto.hasNoDuplicates(referencedRecordIds);
        }
    }

    /**
     * 생성모음 기록 정리하기 임시저장 요청 (PUT /records/variation/{record_id}/setup)
     * - 기록 정리하기 화면의 현재 값 전체를 받는다. 보내지 않은 필드는 null(비우기)로 처리한다.
     * - 결과물마다 variation_item_id로 기존 변화 항목과 연결해, 편집하기에서 쓴 변화 이름·프롬프트를 유지한다.
     * - 필수: 결과물 유형, 결과물 2~10개 ([시작하기] 조건과 같음)
     */
    public record SaveSetupVariationRequestDto(
            @Size(max = 50)
            String title,

            @NotNull
            MaterialType resultType,

            @Size(max = 40)
            String aiContextSummary,

            // 파일 합계 50MB 미만 (텍스트·링크 제외). 합계 검사는 서비스에서
            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 업로드 결과물 2~10개 (배열 순서 = 변화 순서)
            @NotNull
            @Size(min = 2, max = 10)
            List<@NotNull @Valid VariationMaterialRequestDto> variationMaterials,

            // 본인이 작성한 제작과정 기록 (소유권·유형은 서비스에서 확인)
            List<@NotNull @Positive Long> referencedRecordIds
    ) implements SetupRequest {

        @AssertTrue(message = "모든 결과물은 결과물 유형과 같은 유형이어야 합니다.")
        public boolean isVariationMaterialsTypeMatched() {
            if (resultType == null || variationMaterials == null) {
                return true;
            }
            return variationMaterials.stream()
                    .filter(item -> item != null && item.material() != null && item.material().materialType() != null)
                    .allMatch(item -> item.material().materialType() == resultType);
        }

        // 새로 추가한 결과물(variation_item_id = null)은 중복 검사에서 제외
        @AssertTrue(message = "변화 항목은 중복될 수 없습니다.")
        public boolean isVariationItemIdsUnique() {
            if (variationMaterials == null) {
                return true;
            }
            return RecordDto.hasNoDuplicates(variationMaterials.stream()
                    .filter(item -> item != null && item.variationItemId() != null)
                    .map(VariationMaterialRequestDto::variationItemId)
                    .toList());
        }

        @AssertTrue(message = "참조 기록은 중복될 수 없습니다.")
        public boolean isReferencedRecordIdsUnique() {
            return RecordDto.hasNoDuplicates(referencedRecordIds);
        }
    }

    /**
     * 생성모음 결과물 (정리하기 임시저장용)
     * - variation_item_id: 이미 저장된 결과물이면 필수, 새로 추가한 결과물이면 null
     * - material: 결과물 자료. 검증은 MaterialRequestDto 규칙을 그대로 사용
     */
    public record VariationMaterialRequestDto(
            @Positive
            Long variationItemId,

            @NotNull
            @Valid
            MaterialRequestDto material
    ) {
    }

    /**
     * 생성모음 기록 정리하기 임시저장 응답
     * - variationItemIds: 저장 후 변화 항목 ID (variation_materials 순서와 같음). 새로 만든 항목의 ID도 포함
     * - 프론트는 이 값을 보관해 내용 편집하기 화면과 다음 정리하기 저장에서 사용한다.
     */
    public record SaveSetupVariationResponseDto(
            Long recordId,
            List<Long> variationItemIds,
            LocalDateTime updatedAt
    ) {
    }

}
