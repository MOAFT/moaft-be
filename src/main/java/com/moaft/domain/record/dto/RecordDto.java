package com.moaft.domain.record.dto;

import com.moaft.domain.record.entity.Record;
import com.moaft.domain.material.enums.MaterialType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
/**
 * 제작과정·생성모음 기록이 함께 쓰는 DTO
 */
public class RecordDto {
    /**
     * 기록 정리하기 화면의 공통 값 (제작과정·생성모음 공통)
     * - 기록 생성, 정리하기 임시저장에서 Record의 공통 필드를 채울 때 사용
     */
    public interface SetupRequest {
        String title();
        MaterialType resultType();
        String aiContextSummary();
        List<MaterialRequestDto> aiInputs();
    }


    /**
     * 자료 (RecordMaterial)
     * - material_role은 서버가 자료가 들어 있는 필드 위치로 정한다.
     * - display_order는 배열 순서로 정한다.
     */
    public record MaterialRequestDto(
            @Schema(description = "자료 유형. 유형에 맞는 값 하나만 입력", example = "IMAGE")
            @NotNull
            MaterialType materialType,

            // IMAGE·VIDEO·FILE: 본인이 업로드 완료한 파일만 허용 (소유권·업로드 상태는 서비스에서 확인)
            @Schema(description = "파일 ID. IMAGE·VIDEO·FILE일 때만 입력", example = "1")
            @Positive
            Long mediaAssetId,

            // TEXT: 글자 수 상한은 기능명세서 공통 첨부 자료 정책 확정 후 추가
            @Schema(description = "텍스트 내용. TEXT일 때만 입력")
            String textContent,

            // LINK: http·https만 허용
            @Schema(description = "링크 주소(http, https). LINK일 때만 입력")
            @Size(max = 2000)
            @URL(regexp = "^https?://.*")
            String externalUrl
    ) {

        @Schema(hidden = true)   // 검증용 메서드라 API 문서에서 제외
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
     * 기록 생성 응답 (제작과정·생성모음 공통)
     */
    public record CreateResponseDto(
            @Schema(description = "기록 ID", example = "1")
            Long recordId,

            @Schema(description = "공유 링크에 사용하는 키(UUID)", example = "3f2b8c1e-7a4d-4e0b-9c55-1d2e3f4a5b6c")
            String shareKey,

            @Schema(description = "생성 일시", example = "2026-12-30T01:30:00")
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
    /**
     * 임시저장 응답 (제작과정·생성모음 공통)
     * - updatedAt은 flush 이후에 읽어야 이번 저장 시각이 들어간다.
     */
    public record SaveResponseDto(
            Long recordId,
            LocalDateTime updatedAt
    ) {

        public static SaveResponseDto from(Record record) {
            return new SaveResponseDto(record.getId(), record.getUpdatedAt());
        }


    }

    // ===== 검증 헬퍼 (같은 패키지의 ProductionRecordDto, VariationRecordDto에서도 사용) =====

    static boolean hasNoDuplicates(List<?> values) {
        if (values == null) {
            return true;
        }
        return new HashSet<>(values).size() == values.size();
    }
    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }


}