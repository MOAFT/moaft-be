package com.moaft.domain.ai.entity;

import com.moaft.domain.record.entity.Record;
import com.moaft.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_analysis_job")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AiAnalysisJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "record_id")
    private Record record;                      // 분석 대상 초안 (선택)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private AnalysisType analysisType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, columnDefinition = "VARCHAR(20)")
    private AnalysisJobStatus status = AnalysisJobStatus.PENDING;

    @Column(nullable = false)
    private int attemptCount = 1;

    @Column(columnDefinition = "JSON")
    private String requestData;

    @Column(length = 500)
    private String errorMessage;                // 실패했을 때만

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    private LocalDateTime completedAt;          // 완료됐을 때만, 코드에서 직접 넣음

    @Column(nullable = true, columnDefinition = "JSON")
    private String resultData;                  // AI 분석 후보 전체 (완료 전·실패 시 null)

    public static AiAnalysisJob pending(User user, Record record, AnalysisType analysisType, LocalDateTime requestedAt,
                                        String requestData) {
        AiAnalysisJob job = new AiAnalysisJob();
        job.user = user;
        job.record = record;
        job.analysisType = analysisType;
        job.requestedAt = requestedAt;
        job.requestData = requestData;
        return job;
    }

    public void retry(String requestData) {
        this.requestData = requestData;
        attemptCount++;
        status = AnalysisJobStatus.PENDING;
        errorMessage = null;
        completedAt = null;
        resultData = null;
    }

    public boolean start() {
        if (status != AnalysisJobStatus.PENDING) {
            return false;
        }
        status = AnalysisJobStatus.RUNNING;
        return true;
    }

    public void complete(String resultData, LocalDateTime completedAt) {
        if (status == AnalysisJobStatus.RUNNING) {
            this.resultData = resultData;
            this.completedAt = completedAt;
            status = AnalysisJobStatus.DONE;
        }
    }

    public void fail(String errorMessage, LocalDateTime completedAt) {
        if (status == AnalysisJobStatus.PENDING || status == AnalysisJobStatus.RUNNING) {
            this.errorMessage = errorMessage;
            this.completedAt = completedAt;
            status = AnalysisJobStatus.FAILED;
        }
    }
}
