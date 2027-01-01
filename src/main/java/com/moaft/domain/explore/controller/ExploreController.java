package com.moaft.domain.explore.controller;

import com.moaft.domain.explore.dto.HomeResponse;
import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PopularCreatorResponse;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSummaryResponse;
import com.moaft.domain.explore.service.ExploreService;
import com.moaft.global.response.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/explore")
@RequiredArgsConstructor
public class ExploreController {

    private final ExploreService exploreService;

    @GetMapping("/home")
    public HomeResponse getHome(@AuthenticationPrincipal Long userId) {
        return exploreService.getHome(userId);
    }

    @GetMapping("/records")
    public PageResponse<RecordSummaryResponse> searchPublicRecords(
            @Valid @ModelAttribute PublicRecordSearchRequest request
    ) {
        return exploreService.searchPublicRecords(request);
    }

    @GetMapping("/popular-creators")
    public PageResponse<PopularCreatorResponse> getPopularCreators(
            @Valid @ModelAttribute PopularCreatorListRequest request
    ) {
        return exploreService.getPopularCreators(request);
    }
}
