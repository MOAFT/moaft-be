package com.moaft.domain.explore.controller;

import com.moaft.domain.explore.dto.HomeResponse;
import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PopularCreatorResponse;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSummaryResponse;
import com.moaft.domain.explore.service.ExploreService;
import com.moaft.global.response.ErrorResponse;
import com.moaft.global.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "탐색", description = "홈 미리보기, 공개 기록 검색, 인기 크리에이터 조회")
@ApiResponse(responseCode = "401", description = "인증 필요",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@RestController
@RequestMapping("/api/v1/explore")
@RequiredArgsConstructor
public class ExploreController {

    private final ExploreService exploreService;

    @Operation(summary = "홈 탐색 미리보기 조회", description = """
            각 영역에서 최대 10개씩 반환합니다.

            - 이어서 작성하기(drafts) – 내 임시 저장 기록을 최근 수정순으로 조회합니다.
            - 최근 북마크(recent_bookmarks) – 내가 북마크한 공개 발행 기록을 최근 저장순으로 조회합니다.
            - 최근 인기(recent_popular) – 전체 공개 발행 기록을 누적 조회 수와 저장 수의 합이 높은 순으로 조회합니다.
            """)
    @ApiResponse(responseCode = "200", description = "홈 탐색 미리보기 조회 성공", useReturnTypeSchema = true)
    @GetMapping("/home")
    public HomeResponse getHome(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
        return exploreService.getHome(userId);
    }

    @Operation(summary = "공개 기록 목록 조회", description = """
            공개된 발행 기록을 검색합니다. 결과물 유형과 카테고리는 각각 여러 개 선택할 수 있습니다.
            정렬은 최신순(LATEST), 조회 수와 저장 수를 합산한 인기순(POPULAR), 저장 수순(MOST_SAVED)을 지원합니다.
            """)
    @ApiResponse(responseCode = "200", description = "공개 기록 목록 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 검색 조건 또는 페이지 범위",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/records")
    public PageResponse<RecordSummaryResponse> searchPublicRecords(
            @ParameterObject @Valid @ModelAttribute PublicRecordSearchRequest request
    ) {
        return exploreService.searchPublicRecords(request);
    }

    @Operation(summary = "인기 크리에이터 목록 조회", description = """
            프로필을 공개한 제작자 중 공개 발행 기록의 저장 수가 1건 이상인 제작자를 조회합니다.
            전체 공개 발행 기록의 저장 수 합계가 높은 순으로 정렬하며, 동점이면 제작자 ID가 작은 순으로 표시합니다.
            """)
    @ApiResponse(responseCode = "200", description = "인기 크리에이터 목록 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 페이지 번호 또는 크기",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/popular-creators")
    public PageResponse<PopularCreatorResponse> getPopularCreators(
            @ParameterObject @Valid @ModelAttribute PopularCreatorListRequest request
    ) {
        return exploreService.getPopularCreators(request);
    }
}
