package com.moaft.domain.ai.service;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.ai.entity.AnalysisJobStatus;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.entity.Record;
import com.moaft.domain.record.enums.RecordType;
import com.moaft.domain.user.entity.User;
import com.moaft.global.exception.BusinessException;
import com.moaft.global.exception.ErrorCode;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.core.task.TaskExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/[^?]+(?:[?].*)?")
@Import({AiAnalysisJobService.class, AiAnalysisJobWorker.class, AiAnalysisRecordSubmissionService.class,
        JacksonAutoConfiguration.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AiAnalysisJobServiceTest {

    @Autowired
    private AiAnalysisJobService jobs;

    @Autowired
    private AiAnalysisRecordSubmissionService submissions;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private AiAnalysisService analysis;

    @MockitoBean(name = "applicationTaskExecutor")
    private TaskExecutor executor;

    private final AiAnalysisDto.Request request = new AiAnalysisDto.Request(
            RecordType.PRODUCTION, "IMAGE", "이미지", "포스터 제작", List.of(), null, null);

    private String oauthId;
    private User user;

    @BeforeEach
    void insertUser() {
        oauthId = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO users (username, nickname, social_provider, oauth_id, created_at, updated_at)
                VALUES (?, 'job-test', 'GOOGLE', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "job" + oauthId.substring(0, 7), oauthId);
        Long userId = jdbc.queryForObject("SELECT id FROM users WHERE oauth_id = ?", Long.class, oauthId);
        user = entityManager.getReference(User.class, userId);
    }

    @AfterEach
    void deleteUserAndJobs() {
        jdbc.update("DELETE FROM users WHERE social_provider = 'GOOGLE' AND oauth_id = ?", oauthId);
    }

    @Test
    void dispatchesAfterCommitAndPersistsTheResult() {
        Long recordId = insertRecord("PRODUCTION", null);

        var submitted = new TransactionTemplate(transactionManager).execute(transaction -> {
            Record record = entityManager.find(Record.class, recordId);
            var job = jobs.createJob(user, record, request);
            assertThat(job.status()).isEqualTo(AnalysisJobStatus.PENDING);
            assertThat(job.recordId()).isEqualTo(recordId);
            verifyNoInteractions(executor);
            return job;
        });

        Long id = submitted.analysisId();
        Long userId = user.getId();
        assertThatThrownBy(() -> jobs.getResult(id, userId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_ANALYSIS_RESULT_UNAVAILABLE));
        when(analysis.analyzeProduction(request)).thenAnswer(invocation -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            assertThat(jobs.getStatus(id, userId).status()).isEqualTo(AnalysisJobStatus.RUNNING);
            return new AiAnalysisDto.ProductionResult("포스터", List.of("책"), "행사 포스터", List.of());
        });

        Runnable task = dispatchedTask();
        task.run();
        task.run();

        verify(analysis).analyzeProduction(request);
        var completed = jobs.getStatus(id, userId);
        assertThat(completed.status()).isEqualTo(AnalysisJobStatus.DONE);
        assertThat(completed.completedAt()).isNotNull();
        assertThat(jobs.getResult(id, userId).path("title").asString()).isEqualTo("포스터");
        assertThatThrownBy(() -> jobs.getResult(id, -1L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RECORD_ACCESS_DENIED));
    }

    @Test
    void buildsVariationInputFromTheStoredReference() {
        Long sourceId = insertRecord("PRODUCTION", "기존 포스터");
        Long draftId = insertRecord("VARIATION", null);
        jdbc.update("""
                INSERT INTO record_reference (target_record_id, source_record_id, referenced_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """, draftId, sourceId);
        jdbc.update("INSERT INTO production_step (record_id, name) VALUES (?, '초안')", sourceId);
        Long stepId = jdbc.queryForObject("SELECT id FROM production_step WHERE record_id = ?", Long.class, sourceId);
        jdbc.update("INSERT INTO prompt (production_step_id, content) VALUES (?, '포스터 제작')", stepId);
        jdbc.update("""
                INSERT INTO record_material (record_id, production_step_id, material_type, material_role, text_content)
                VALUES (?, ?, 'TEXT', 'INTERMEDIATE_OUTPUT', '스케치')
                """, sourceId, stepId);
        var request = new AiAnalysisDto.Request(RecordType.VARIATION, null, null, null,
                List.of(), null, new AiAnalysisDto.ReferenceRecord("기존 포스터",
                List.of(new AiAnalysisDto.ReferenceStep("초안", List.of("포스터 제작"), List.of("스케치")))));
        when(analysis.analyzeVariation(request)).thenReturn(
                new AiAnalysisDto.VariationResult("포스터 변형", List.of("책"), "포스터", List.of()));

        var job = submissions.submit(draftId, user.getId());
        assertThatThrownBy(() -> submissions.submit(draftId, user.getId()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_ANALYSIS_ALREADY_RUNNING));
        dispatchedTask().run();

        assertThat(jobs.getResult(job.analysisId(), user.getId()).path("title").asString()).isEqualTo("포스터 변형");
    }

    @Test
    void persistsFailureWhenVariationAnalysisThrows() {
        var variation = new AiAnalysisDto.Request(
                RecordType.VARIATION, "IMAGE", "이미지", "포스터 변경", List.of(), null, null);
        var job = jobs.createJob(user, null, variation);
        when(analysis.analyzeVariation(variation)).thenThrow(new BusinessException(ErrorCode.AI_ANALYSIS_FAILED));

        dispatchedTask().run();

        var failed = jobs.getStatus(job.analysisId(), user.getId());
        assertThat(failed.status()).isEqualTo(AnalysisJobStatus.FAILED);
        assertThat(failed.errorMessage()).isEqualTo(ErrorCode.AI_ANALYSIS_FAILED.getMessage());
        assertThat(failed.completedAt()).isNotNull();
    }

    @Test
    void retriesFailedJobWithOriginalInputAndRejectsStaleAttempts() {
        Long recordId = insertRecord("PRODUCTION", null);
        jdbc.update("""
                INSERT INTO record_material (record_id, material_type, material_role, text_content)
                VALUES (?, 'TEXT', 'AI_INPUT', '처음 자료')
                """, recordId);
        var original = new AiAnalysisDto.Request(RecordType.PRODUCTION, null, null, null,
                List.of(new AiAnalysisDto.Material(MaterialType.TEXT, "처음 자료")), null, null);
        var result = new AiAnalysisDto.ProductionResult("결과", List.of("책"), "포스터", List.of());
        when(analysis.analyzeProduction(original)).thenThrow(new BusinessException(ErrorCode.AI_ANALYSIS_FAILED))
                .thenReturn(result);

        var submitted = submissions.submit(recordId, user.getId());
        Long id = submitted.analysisId();
        Runnable oldTask = dispatchedTask();
        oldTask.run();
        assertThat(jobs.getStatus(id, user.getId()).status()).isEqualTo(AnalysisJobStatus.FAILED);
        jdbc.update("UPDATE record_material SET text_content = '바뀐 자료' WHERE record_id = ?", recordId);

        assertThatThrownBy(() -> submissions.retry(id, -1L))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.RECORD_ACCESS_DENIED));
        var retried = submissions.retry(id, user.getId());
        assertThat(retried.analysisId()).isEqualTo(id);
        assertThat(retried.requestedAt()).isEqualTo(submitted.requestedAt());
        assertThat(retried.attemptCount()).isEqualTo(2);
        assertThat(retried.status()).isEqualTo(AnalysisJobStatus.PENDING);
        assertThat(retried.errorMessage()).isNull();
        assertThat(retried.completedAt()).isNull();
        assertThatThrownBy(() -> submissions.retry(id, user.getId()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_ANALYSIS_RETRY_UNAVAILABLE));

        oldTask.run();
        assertThat(jobs.getStatus(id, user.getId()).status()).isEqualTo(AnalysisJobStatus.PENDING);
        dispatchedTask(2).run();

        assertThat(jobs.getStatus(id, user.getId()).attemptCount()).isEqualTo(2);
        assertThat(jobs.getResult(id, user.getId()).path("title").asString()).isEqualTo("결과");
        verify(analysis, times(2)).analyzeProduction(original);
    }

    @Test
    void rebuildsInputForFailedJobsCreatedBeforeSnapshotsWereStored() {
        Long recordId = insertRecord("PRODUCTION", null);
        jdbc.update("""
                INSERT INTO ai_analysis_job (user_id, record_id, analysis_type, status, requested_at, completed_at)
                VALUES (?, ?, 'PRODUCTION', 'FAILED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, user.getId(), recordId);
        Long id = jdbc.queryForObject("SELECT id FROM ai_analysis_job WHERE record_id = ?", Long.class, recordId);
        jdbc.update("""
                INSERT INTO record_material (record_id, material_type, material_role, text_content)
                VALUES (?, 'TEXT', 'AI_INPUT', '저장된 자료')
                """, recordId);
        var request = new AiAnalysisDto.Request(RecordType.PRODUCTION, null, null, null,
                List.of(new AiAnalysisDto.Material(MaterialType.TEXT, "저장된 자료")), null, null);
        when(analysis.analyzeProduction(request)).thenReturn(
                new AiAnalysisDto.ProductionResult("복구 결과", List.of("책"), "포스터", List.of()));

        assertThat(submissions.retry(id, user.getId()).attemptCount()).isEqualTo(2);
        dispatchedTask().run();

        assertThat(jobs.getResult(id, user.getId()).path("title").asString()).isEqualTo("복구 결과");
    }

    @Test
    void doesNotDispatchWhenSubmissionRollsBack() {
        Long id = new TransactionTemplate(transactionManager).execute(transaction -> {
            Long submittedId = jobs.createJob(user, null, request).analysisId();
            transaction.setRollbackOnly();
            return submittedId;
        });

        verifyNoInteractions(executor, analysis);
        assertThatThrownBy(() -> jobs.getStatus(id, user.getId()))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.AI_ANALYSIS_JOB_NOT_FOUND));
    }

    private Runnable dispatchedTask() {
        return dispatchedTask(1);
    }

    private Runnable dispatchedTask(int count) {
        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);
        verify(executor, times(count)).execute(captor.capture());
        return captor.getAllValues().getLast();
    }

    private Long insertRecord(String recordType, String title) {
        String shareKey = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO record (user_id, record_type, title, share_key, created_at, updated_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, user.getId(), recordType, title, shareKey);
        return jdbc.queryForObject("SELECT id FROM record WHERE share_key = ?", Long.class, shareKey);
    }
}
