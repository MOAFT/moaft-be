package com.moaft.domain.record.dto;
import com.moaft.domain.record.dto.RecordDto.MaterialRequestDto;
import com.moaft.domain.record.dto.RecordDto.SetupRequest;

import com.moaft.domain.material.enums.MaterialType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class ProductionRecordDto {
    /**
     * 제작과정 기록 생성 요청 (POST /records/production)
     * - 기록이 아직 없을 때 한 번 호출: [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]
     * - 서버는 형식·길이·유형 일치만 검증한다.
     *   [시작하기] 필수값(결과물 유형, 최종 결과물)은 프론트가 확인하고, 발행 조건은 기록 발행 API에서 검증한다.
     */
    public record SetUpProductionRequest(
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
            RecordDto.MaterialRequestDto finalResult
    ) implements SetupRequest {

        // result_type과 final_result를 함께 보냈을 때만 유형 일치 검사
        @AssertTrue(message = "최종 결과물의 자료 유형은 결과물 유형과 같아야 합니다.")
        public boolean isFinalResultTypeMatched() {
            if (resultType == null || finalResult == null || finalResult.materialType() == null) {
                return true;
            }
            return finalResult.materialType() == resultType;
        }
    }

    /**
     * 제작과정 기록 정리하기 임시저장 요청 (PUT /records/production/{record_id}/setup)
     * - 기록 정리하기 화면의 현재 값 전체를 받는다. 보내지 않은 필드는 null(비우기)로 처리한다.
     * - 단계·프롬프트·태그·카테고리 등 내용 편집하기 화면 데이터는 이 요청으로 바뀌지 않는다.
     */
    public record SaveSetupProductionRequestDto(
            @Size(max = 50)
            String title,

            MaterialType resultType,

            @Size(max = 40)
            String aiContextSummary,

            // 파일 합계 50MB 미만 (텍스트·링크 제외). 합계 검사는 서비스에서
            List<@NotNull @Valid MaterialRequestDto> aiInputs,

            // 최종 결과물 1개, 50MB 미만
            @Valid
            MaterialRequestDto finalResult
    ) implements SetupRequest {

        // result_type과 final_result를 함께 보냈을 때만 유형 일치 검사
        @AssertTrue(message = "최종 결과물의 자료 유형은 결과물 유형과 같아야 합니다.")
        public boolean isFinalResultTypeMatched() {
            if (resultType == null || finalResult == null || finalResult.materialType() == null) {
                return true;
            }
            return finalResult.materialType() == resultType;
        }
    }
}
