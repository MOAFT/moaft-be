package com.moaft.domain.explore.repository;

import com.moaft.domain.explore.dto.PopularCreatorListRequest;
import com.moaft.domain.explore.dto.PublicRecordSearchRequest;
import com.moaft.domain.explore.dto.RecordSortType;
import com.moaft.domain.material.entity.QMediaAsset;
import com.moaft.domain.material.enums.MaterialRole;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordStatus;
import com.moaft.domain.record.enums.RecordType;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.NumberExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.moaft.domain.material.entity.QRecordMaterial.recordMaterial;
import static com.moaft.domain.record.entity.QProductionStepTool.productionStepTool;
import static com.moaft.domain.record.entity.QRecord.record;
import static com.moaft.domain.record.entity.QRecordTag.recordTag;
import static com.moaft.domain.record.entity.QSavedRecord.savedRecord;
import static com.moaft.domain.record.entity.QVariationItem.variationItem;
import static com.moaft.domain.user.entity.QUser.user;

@Repository
@RequiredArgsConstructor
public class ExploreQueryRepository {

    private static final int HOME_SECTION_LIMIT = 10;

    private final JPAQueryFactory queryFactory;

    public Page<PopularCreatorRow> findPopularCreators(PopularCreatorListRequest request) {
        var pageable = PageRequest.of(request.page(), request.size());
        var profile = new QMediaAsset("profile");
        var conditions = publicPublishedRecord().and(user.isProfilePublic.isTrue());
        var totalSavedCount = savedRecord.id.count();

        // 공개 기록에 저장이 한 건 이상 남아 있는 제작자만 집계한다.
        var content = queryFactory
                .select(Projections.constructor(PopularCreatorRow.class,
                        user.id, user.nickname, profile.storageKey, totalSavedCount))
                .from(savedRecord)
                .join(savedRecord.record, record)
                .join(record.user, user)
                .leftJoin(user.profileImage, profile)
                .where(conditions)
                .groupBy(user.id, user.nickname, profile.storageKey)
                .orderBy(totalSavedCount.desc(), user.id.asc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        return PageableExecutionUtils.getPage(content, pageable, () ->
                queryFactory.select(user.id.countDistinct())
                        .from(savedRecord)
                        .join(savedRecord.record, record)
                        .join(record.user, user)
                        .where(conditions)
                        .fetchOne());
    }

    private BooleanExpression publicPublishedRecord() {
        return record.isPublic.isTrue().and(record.status.eq(RecordStatus.PUBLISHED));
    }

    public record DraftRow(Long recordId, String title, RecordType recordType, LocalDateTime updatedAt) {}

    public record BookmarkRow(Long recordId, String title, RecordType recordType, Long userId,
                              String nickname, String profileImageKey, LocalDateTime savedAt) {}

    public record PopularRow(Long recordId, String title, RecordType recordType, Long userId, String nickname,
                             String profileImageKey, Integer viewCount, Long savedCount, LocalDateTime createdAt) {}

    public List<DraftRow> findRecentDrafts(Long userId) {
        return queryFactory.select(Projections.constructor(DraftRow.class,
                        record.id, record.title, record.recordType, record.updatedAt))
                .from(record)
                .where(record.user.id.eq(userId), record.status.eq(RecordStatus.DRAFT))
                .orderBy(record.updatedAt.desc(), record.id.desc())
                .limit(HOME_SECTION_LIMIT)
                .fetch();
    }

    public List<BookmarkRow> findRecentBookmarks(Long userId) {
        var profile = new QMediaAsset("profile");
        return queryFactory.select(Projections.constructor(BookmarkRow.class,
                        record.id, record.title, record.recordType, user.id, user.nickname,
                        profile.storageKey, savedRecord.savedAt))
                .from(savedRecord)
                .join(savedRecord.record, record)
                .join(record.user, user)
                .leftJoin(user.profileImage, profile)
                .where(savedRecord.user.id.eq(userId), publicPublishedRecord())
                .orderBy(savedRecord.savedAt.desc(), savedRecord.id.desc())
                .limit(HOME_SECTION_LIMIT)
                .fetch();
    }

    public List<PopularRow> findPopularRecords() {
        var profile = new QMediaAsset("profile");
        var savedCount = savedCountExpression();
        return queryFactory.select(Projections.constructor(PopularRow.class,
                        record.id, record.title, record.recordType, user.id, user.nickname,
                        profile.storageKey, record.viewCount, savedCount, record.createdAt))
                .from(record)
                .join(record.user, user)
                .leftJoin(user.profileImage, profile)
                .where(publicPublishedRecord())
                .orderBy(primaryOrder(RecordSortType.POPULAR, savedCount), record.id.desc())
                .limit(HOME_SECTION_LIMIT)
                .fetch();
    }

    private NumberExpression<Long> savedCountExpression() {
        return Expressions.numberTemplate(Long.class, "{0}",
                JPAExpressions.select(savedRecord.id.count()).from(savedRecord)
                        .where(savedRecord.record.eq(record)));
    }

    public Page<PublicRecordRow> searchPublicRecords(PublicRecordSearchRequest request) {
        var pageable = PageRequest.of(request.page(), request.size());
        var conditions = searchConditions(request);
        var profile = new QMediaAsset("profile");
        var savedCount = savedCountExpression();

        List<Tuple> rows = queryFactory
                .select(record.id, record.title, record.description, record.recordType, record.resultType,
                        record.category, user.id, user.nickname, profile.storageKey,
                        savedCount, record.createdAt)
                .from(record)
                .join(record.user, user)
                .leftJoin(user.profileImage, profile)
                .where(conditions)
                .orderBy(primaryOrder(request.sort(), savedCount), record.id.desc())
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        List<Long> ids = rows.stream().map(row -> row.get(record.id)).toList();
        var tags = findTags(ids);
        var thumbnails = findThumbnails(ids);
        var content = rows.stream().map(row -> {
            Long id = row.get(record.id);
            return new PublicRecordRow(id, row.get(record.title), row.get(record.description),
                    row.get(record.recordType), row.get(record.resultType), row.get(record.category),
                    thumbnails.get(id), row.get(user.id), row.get(user.nickname),
                    row.get(profile.storageKey), tags.getOrDefault(id, List.of()),
                    row.get(savedCount), row.get(record.createdAt));
        }).toList();

        return PageableExecutionUtils.getPage(content, pageable, () ->
                queryFactory.select(record.id.count()).from(record).where(conditions).fetchOne());
    }

    private BooleanBuilder searchConditions(PublicRecordSearchRequest request) {
        var conditions = new BooleanBuilder(publicPublishedRecord());
        if (!request.resultTypes().isEmpty()) {
            conditions.and(record.resultType.in(request.resultTypes()));
        }
        if (!request.categories().isEmpty()) {
            conditions.and(record.category.in(request.categories()));
        }
        if (StringUtils.hasText(request.keyword())) {
            String keyword = request.keyword().strip();
            var tagMatches = JPAExpressions.selectOne().from(recordTag)
                    .where(recordTag.record.eq(record), recordTag.tag.name.containsIgnoreCase(keyword)).exists();
            var productionToolMatches = JPAExpressions.selectOne().from(productionStepTool)
                    .where(productionStepTool.productionStep.record.eq(record),
                            productionStepTool.tool.name.containsIgnoreCase(keyword)).exists();
            var variationToolMatches = JPAExpressions.selectOne().from(variationItem)
                    .where(variationItem.record.eq(record),
                            variationItem.tool.name.containsIgnoreCase(keyword)).exists();
            conditions.and(record.title.containsIgnoreCase(keyword)
                    .or(record.description.containsIgnoreCase(keyword))
                    .or(tagMatches).or(productionToolMatches).or(variationToolMatches));
        }
        return conditions;
    }

    private OrderSpecifier<?> primaryOrder(RecordSortType sort, NumberExpression<Long> savedCount) {
        return switch (sort) {
            case LATEST -> record.createdAt.desc();
            case MOST_SAVED -> savedCount.desc();
            case POPULAR -> savedCount.add(record.viewCount).desc();
        };
    }

    private Map<Long, List<String>> findTags(List<Long> ids) {
        Map<Long, List<String>> tags = new HashMap<>();
        if (!ids.isEmpty()) {
            var recordId = recordTag.record.id;
            var name = recordTag.tag.name;
            queryFactory.select(recordId, name).from(recordTag)
                    .where(recordId.in(ids)).orderBy(recordTag.tag.id.asc()).fetch()
                    .forEach(row -> tags.computeIfAbsent(row.get(recordId), key -> new ArrayList<>())
                            .add(row.get(name)));
        }
        return tags;
    }

    public Map<Long, String> findThumbnails(List<Long> ids) {
        Map<Long, String> thumbnails = new HashMap<>();
        if (ids.isEmpty()) {
            return thumbnails;
        }
        var asset = new QMediaAsset("asset");
        var recordId = recordMaterial.record.id;
        var rows = queryFactory.select(recordId, asset.thumbnailStorageKey, asset.storageKey)
                .from(recordMaterial).join(recordMaterial.mediaAsset, asset)
                .where(recordId.in(ids),
                        recordMaterial.materialRole.in(MaterialRole.FINAL_OUTPUT, MaterialRole.VARIATION_OUTPUT),
                        asset.thumbnailStorageKey.isNotNull().or(asset.mediaType.eq(MaterialType.IMAGE)))
                .orderBy(recordMaterial.displayOrder.asc(), recordMaterial.id.asc())
                .fetch();
        for (Tuple row : rows) {
            String key = row.get(asset.thumbnailStorageKey);
            thumbnails.putIfAbsent(row.get(recordId), key != null ? key : row.get(asset.storageKey));
        }
        return thumbnails;
    }
}
