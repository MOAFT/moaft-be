package com.moaft.domain.record.controller;

import com.moaft.domain.record.dto.ToolResponse;
import com.moaft.domain.record.service.ToolService;
import com.moaft.global.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "도구", description = "기록 작성 시 선택할 수 있는 기본 제공 도구")
@RestController
@RequestMapping("/api/v1/tools")
@RequiredArgsConstructor
public class ToolController {

    private final ToolService toolService;

    @Operation(summary = "기본 제공 도구 목록 조회", description = """
            기본 제공 도구 전체를 도구 ID 오름차순으로 반환합니다. 사용자가 직접 추가한 도구는 제외합니다.
            클라이언트에서 도구명(name)과 별칭(aliases)으로 검색할 수 있습니다. 별칭이 없으면 빈 배열을 반환합니다.
            """)
    @ApiResponse(responseCode = "200", description = "기본 제공 도구 목록 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "인증 필요",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public List<ToolResponse> getPresetTools() {
        return toolService.getPresetTools();
    }
}
