package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialType;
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
    // 제작·변화 과정 생성 요청의 공통 값
    public interface CreateRequest {
        String title();
        MaterialType resultType();
        String aiContextSummary();
        List<MaterialRequestDto> aiInputs();
    }
    /**
     * 제작 과정 기록 생성 요청 (POST /records/production)
     * - 기록이 아직 없을 때 한 번 호출: [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]
     * - 서버는 형식·길이·유형 일치만 검증한다.
     *   [시작하기] 필수값(결과물 유형, 최종 결과물)은 프론트가 확인하고, 발행 조건은 기록 발행 API에서 검증한다.
     */
    public record CreateProductionRequestDto(
            // 발행 시 필수 (기록 발행 API에서 검증)
            @Size(max = 50)
            String title,

            // 시작하기·발행 시 필수. 첫 화면 임시저장에서는 비어 있을 수 있음
            MaterialType resultType,

            @Size(max = 40)
            String aiContextSummary,

            // 파일 합계 50MB 미만 (텍스트·링크 제외). 합계 검사는 서비스에서
            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 최종 결과물 1개. 시작하기·발행 시 필수. 첫 화면 임시저장에서는 비어 있을 수 있음
            @Valid
            MaterialRequestDto finalResult
    ) implements CreateRequest {

        // result_type과 final_result를 함께 보냈을 때만 유형 일치 검사
        @AssertTrue(message = "최종 결과물의 자료 유형은 결과물 유형과 같아야 합니다.")
        public boolean isFinalResultTypeMatched() {
            if (resultType == null || finalResult == null || finalResult.materialType() == null) {
                return true;
            }
            return finalResult.materialType().name().equals(resultType.name());
        }
    }
    public record CreateVariationRequestDto(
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
    ) implements CreateRequest {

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
            return hasNoDuplicates(referencedRecordIds);
        }
    }
    private static boolean hasNoDuplicates(List<?> values) {
        if (values == null) {
            return true;
        }
        return new HashSet<>(values).size() == values.size();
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

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

}