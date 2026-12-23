package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.domain.record.enums.ResultType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

public class RecordDto {

    /**
     * 기록 생성 요청 (POST /records)
     * - 첫 입력 화면(REC-P-01, REC-V-01)에서 입력하는 값만 받는다.
     * - 설명·카테고리·해시태그·단계·변화·공개 설정은 편집 화면에서 기록 수정 API로 저장한다.
     * - 기록은 DRAFT로 생성되며, 발행 조건은 기록 발행 API에서 검증한다.
     */
    public record CreateRequestDto(
            @NotNull
            RecordType recordType,

            // 임시저장 시 함께 보낼 수 있음. 발행 시 필수 (기록 발행 API에서 검증)
            @Size(max = 50)
            String title,

            @NotNull
            ResultType resultType,

            @Size(max = 40)
            String aiContextSummary,

            // 기기에서 업로드, 텍스트 추가만 해당
            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 제작 과정만. 필수 1개
            @Valid
            MaterialRequestDto finalResult,

            // 변화 과정만. 필수 2~10개, 모두 result_type과 같은 유형 (배열 순서 = 변화 순서)
            List<@NotNull @Valid MaterialRequestDto> variationMaterials,

            // 변화 과정만. 본인이 작성한 제작 과정 기록 (소유권·유형은 서비스에서 확인)
            List<@NotNull @Positive Long> referencedRecordIds
    ) {

        private static final int MIN_VARIATION_MATERIAL_COUNT = 2;
        private static final int MAX_VARIATION_MATERIAL_COUNT = 10;

        @AssertTrue(message = "변화 과정 기록은 결과물이 2개 이상 10개 이하여야 합니다.")
        public boolean isVariationMaterialCountValid() {
            if (recordType != RecordType.VARIATION) {
                return true;
            }
            int count = variationMaterials == null ? 0 : variationMaterials.size();
            return count >= MIN_VARIATION_MATERIAL_COUNT && count <= MAX_VARIATION_MATERIAL_COUNT;
        }

        @AssertTrue(message = "변화 과정의 모든 결과물은 결과물 유형과 같은 유형이어야 합니다.")
        public boolean isVariationMaterialsTypeMatched() {
            if (isEmpty(variationMaterials) || resultType == null) {
                return true;
            }
            return variationMaterials.stream()
                    .filter(material -> material != null && material.materialType() != null)
                    .allMatch(material -> material.materialType().name().equals(resultType.name()));
        }

        @AssertTrue(message = "제작 과정 기록은 최종 결과물이 필요합니다.")
        public boolean isFinalResultPresentForProduction() {
            return recordType != RecordType.PRODUCTION || finalResult != null;
        }

        @AssertTrue(message = "최종 결과물의 자료 유형은 결과물 유형과 같아야 합니다.")
        public boolean isFinalResultTypeMatched() {
            if (finalResult == null || finalResult.materialType() == null || resultType == null) {
                return true;
            }
            return finalResult.materialType().name().equals(resultType.name());
        }

        @AssertTrue(message = "제작 과정 기록에는 변화 결과물과 참조 기록을 보낼 수 없습니다.")
        public boolean isProductionFieldsOnly() {
            return recordType != RecordType.PRODUCTION
                    || (isEmpty(variationMaterials) && isEmpty(referencedRecordIds));
        }

        @AssertTrue(message = "변화 과정 기록에는 최종 결과물을 보낼 수 없습니다.")
        public boolean isVariationFieldsOnly() {
            return recordType != RecordType.VARIATION || finalResult == null;
        }

        @AssertTrue(message = "참조 기록은 중복될 수 없습니다.")
        public boolean isReferencedRecordIdsUnique() {
            return hasNoDuplicates(referencedRecordIds);
        }
    }

    /**
     * 자료 (RecordMaterial)
     * - material_role은 서버가 자료가 들어 있는 필드 위치로 정한다.
     * - display_order는 배열 순서로 정한다.
     */
    public record MaterialRequestDto(
            @NotNull
            MaterialType materialType,

            // IMAGE·VIDEO·FILE: 본인이 업로드 완료한 파일만 허용 (소유권·업로드 상태는 서비스에서 확인)
            @Positive
            Long mediaAssetId,

            // TEXT: 글자 수 상한은 기능명세서 공통 첨부 자료 정책 확정 후 추가
            String textContent,

            // LINK: http·https만 허용
            @Size(max = 2000)
            @URL(regexp = "^https?://.*")
            String externalUrl
    ) {

        @AssertTrue(message = "자료 유형에 맞는 값을 하나만 입력해야 합니다.")
        public boolean isContentMatchedWithType() {
            if (materialType == null) {
                return true;
            }
            return switch (materialType) {
                case IMAGE, VIDEO, FILE -> mediaAssetId != null
                        && textContent == null
                        && externalUrl == null;
                case TEXT -> hasText(textContent)
                        && mediaAssetId == null
                        && externalUrl == null;
                case LINK -> hasText(externalUrl)
                        && mediaAssetId == null
                        && textContent == null;
            };
        }
    }

    /**
     * 기록 생성 응답
     */
    public record CreateResponseDto(
            Long recordId,
            String shareKey,
            LocalDateTime createdAt
    ) {

        public static CreateResponseDto from(Record record) {
            return new CreateResponseDto(
                    record.getId(),
                    record.getShareKey(),
                    record.getCreatedAt()
            );
        }
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static boolean hasNoDuplicates(List<?> values) {
        if (values == null) {
            return true;
        }
        return new HashSet<>(values).size() == values.size();
    }
}