package com.moaft.domain.record.dto;

import com.moaft.domain.material.enums.MaterialType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import com.moaft.domain.record.dto.RecordDto.SetupRequest;
import com.moaft.domain.record.dto.RecordDto.MaterialRequestDto;

import java.util.List;

public class VariationRecordDto {
    /**
     * 생성모음 기록 생성 요청 (POST /records/variation)
     * - 기록이 아직 없을 때 한 번 호출: [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]
     * - 서버는 형식·길이·개수 상한·유형 일치만 검증한다.
     */
    public record SetUpVariationRequest(
            @Size(max = 50)
            String title,

            // 시작하기·발행 시 필수. 첫 화면 임시저장에서는 비어 있을 수 있음
            MaterialType resultType,

            @Size(max = 40)
            String aiContextSummary,

            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 업로드 결과물 최대 10개 (배열 순서 = 변화 순서). 최소 2개는 시작하기·발행 시 검사
            @Size(max = 10)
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

}
