package com.moaft.domain.explore.service;

import com.moaft.domain.explore.dto.HomeResponse;
import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PopularCreatorResponse;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSummaryResponse;
import com.moaft.domain.explore.dto.RecordSummaryResponse.AuthorResponse;
import com.moaft.domain.explore.dto.RecordSummaryResponse.CategoryResponse;
import com.moaft.domain.explore.repository.ExploreQueryRepository;
import com.moaft.domain.explore.repository.PublicRecordRow;
import com.moaft.global.response.PageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.LinkedHashSet;
import java.util.List;

@Service
public class ExploreService {

    private final ExploreQueryRepository exploreQueryRepository;
    private final String mediaBaseUrl;

    public ExploreService(ExploreQueryRepository exploreQueryRepository,
                          @Value("${media.base-url}") String mediaBaseUrl) {
        this.exploreQueryRepository = exploreQueryRepository;
        this.mediaBaseUrl = mediaBaseUrl;
    }

    @Transactional(readOnly = true)
    public HomeResponse getHome(Long userId) {
        var drafts = exploreQueryRepository.findRecentDrafts(userId);
        var bookmarks = exploreQueryRepository.findRecentBookmarks(userId);
        var popular = exploreQueryRepository.findPopularRecords();

        var recordIds = new LinkedHashSet<Long>();
        drafts.forEach(row -> recordIds.add(row.recordId()));
        bookmarks.forEach(row -> recordIds.add(row.recordId()));
        popular.forEach(row -> recordIds.add(row.recordId()));
        var thumbnails = exploreQueryRepository.findThumbnails(List.copyOf(recordIds));

        var draftItems = drafts.stream()
                .map(row -> new HomeResponse.Draft(
                        row.recordId(), row.title(), row.recordType(), mediaUrl(thumbnails.get(row.recordId())),
                        row.updatedAt()))
                .toList();
        var bookmarkItems = bookmarks.stream()
                .map(row -> new HomeResponse.Bookmark(
                        row.recordId(), row.title(), row.recordType(), mediaUrl(thumbnails.get(row.recordId())),
                        new AuthorResponse(row.userId(), row.nickname(), mediaUrl(row.profileImageKey())),
                        row.savedAt()))
                .toList();
        var popularItems = popular.stream()
                .map(row -> new HomeResponse.Popular(
                        row.recordId(), row.title(), row.recordType(), mediaUrl(thumbnails.get(row.recordId())),
                        new AuthorResponse(row.userId(), row.nickname(), mediaUrl(row.profileImageKey())),
                        row.viewCount(), row.savedCount(), row.createdAt()))
                .toList();

        return new HomeResponse(draftItems, bookmarkItems, popularItems);
    }

    @Transactional(readOnly = true)
    public PageResponse<RecordSummaryResponse> searchPublicRecords(PublicRecordSearchRequest request) {
        return PageResponse.from(exploreQueryRepository.searchPublicRecords(request).map(this::toSummary));
    }

    @Transactional(readOnly = true)
    public PageResponse<PopularCreatorResponse> getPopularCreators(PopularCreatorListRequest request) {
        var creators = exploreQueryRepository.findPopularCreators(request)
                .map(row -> new PopularCreatorResponse(
                        row.userId(), row.nickname(), mediaUrl(row.profileImageKey()), row.totalSavedCount()));
        return PageResponse.from(creators);
    }

    private RecordSummaryResponse toSummary(PublicRecordRow row) {
        CategoryResponse category = row.category() == null
                ? null : new CategoryResponse(row.category().name(), row.category().getDisplayName());
        AuthorResponse author = new AuthorResponse(
                row.userId(), row.nickname(), mediaUrl(row.profileImageKey()));

        return new RecordSummaryResponse(
                row.recordId(), row.title(), row.description(), row.recordType(), row.resultType(),
                category, mediaUrl(row.thumbnailKey()), author, row.tags(), row.savedCount(), row.createdAt());
    }

    private String mediaUrl(String key) {
        if (!StringUtils.hasText(mediaBaseUrl) || !StringUtils.hasText(key)) {
            return null;
        }
        return UriComponentsBuilder.fromUriString(mediaBaseUrl)
                .pathSegment(key.split("/"))
                .build().encode().toUriString();
    }
}
