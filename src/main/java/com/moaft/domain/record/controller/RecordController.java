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
    @PostMapping
    public ResponseEntity<RecordDto.CreateResponseDto> createRecord(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody RecordDto.CreateProductionRequestDto request
    ) {
        RecordDto.CreateResponseDto response = recordService.createProductionRecord(userId, request);

        return ResponseEntity
                .created(URI.create("/records/" + response.recordId()))
                .body(response);
    }
}