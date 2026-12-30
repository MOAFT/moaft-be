package com.moaft.domain.record.controller;

import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.service.RecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/records")
@RequiredArgsConstructor
public class RecordController {

    private final RecordService recordService;

    /**
     * 기록 생성 (DRAFT)
     * - 첫 입력 화면의 [시작하기] 또는 기록이 아직 없을 때의 첫 임시저장에서 호출한다.
     * - 이후 저장은 기록 수정 API를 사용한다.
     */
    @PostMapping("/production")
    public ResponseEntity<RecordDto.CreateResponseDto> createRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecordDto.CreateProductionRequestDto request
    ) {
        return created(recordService.createProductionRecord(userId, request));
    }

    /**
     * 생성모음 기록 생성 (REC-V-01, REC-V-02)
     * - [시작하기] 또는 첫 화면 임시저장 팝업의 [저장]에서, 기록이 아직 없을 때 한 번 호출
     */
    @PostMapping("/variation")
    public ResponseEntity<RecordDto.CreateResponseDto> createVariationRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecordDto.CreateVariationRequestDto request
    ) {
        return created(recordService.createVariationRecord(userId, request));
    }

    // 201 Created + Location: /records/{record_id}
    private ResponseEntity<RecordDto.CreateResponseDto> created(RecordDto.CreateResponseDto response) {
        return ResponseEntity
                .created(URI.create("/records/" + response.recordId()))
                .body(response);
    }
}