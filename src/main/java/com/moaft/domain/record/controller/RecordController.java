package com.moaft.domain.record.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 기록 유형(제작 과정·생성모음)과 상관없는 기록 API
 * - 상세 조회 GET /records/{record_id}, 삭제, 발행 POST /records/{record_id}/publish, 복제 등을 여기에 둔다.
 * - 유형별 API는 ProductionRecordController, VariationRecordController에 있다.
 */
@Tag(name = "기록", description = "기록 공통 (상세 조회·삭제·발행·복제)")
@RestController
@RequestMapping("/records")
@RequiredArgsConstructor
public class RecordController {
}
