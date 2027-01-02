package com.moaft.domain.record.entity;

import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.dto.ProductionRecordDto.SetUpProductionRequest;
import com.moaft.domain.record.dto.RecordDto;
import com.moaft.domain.record.enums.Category;
import com.moaft.domain.record.enums.RecordStatus;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.domain.user.entity.User;
import com.moaft.global.common.BaseEntity;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Table(name = "record")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Record extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private RecordType recordType;

    @Column(length = 50)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, columnDefinition = "VARCHAR(20)")
    private MaterialType resultType;

    @Enumerated(EnumType.STRING)
    @Column(length = 30, columnDefinition = "VARCHAR(30)")
    private Category category;

    private Integer estimatedDuration;

    @Column
    private String aiContextSummary;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isPublic = false;

    @Column(nullable = false, columnDefinition = "TINYINT(1)")
    private Boolean isCopyable = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private RecordStatus status = RecordStatus.DRAFT;

    @Column(nullable = false, length = 36, unique = true, columnDefinition = "CHAR(36)")
    private String shareKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "copied_from_record_id")
    private Record copiedFrom;

    @Column(nullable = false)
    private Integer viewCount = 0;

    // 첫 입력 화면의 값으로 임시저장(DRAFT) 기록을 만든다.
    // 공개 여부·복제 허용·상태·조회수는 필드 기본값(비공개, 복제 비허용, DRAFT, 0)을 따른다.

    public static Record createDraftRecord(User user, RecordType recordType, RecordDto.SetupRequest request) {
        Record record = new Record();
        record.user = user;
        record.recordType = recordType;
        record.title = request.title();
        record.resultType = request.resultType();
        record.aiContextSummary = request.aiContextSummary();
        record.shareKey = UUID.randomUUID().toString();
        return record;
    }

    // 기록 정리하기 화면의 공통 값으로 갱신 (제작과정·생성모음 공통)
    public void updateSetup(RecordDto.SetupRequest request) {
        this.title = request.title();
        this.resultType = request.resultType();
        // 결과물 유형이 바뀌어 기존 카테고리가 맞지 않으면 비움
        if (this.category != null && !this.category.belongsTo(this.resultType)) {
            this.category = null;
        }
    }
}