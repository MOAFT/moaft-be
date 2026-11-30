package com.moaft.domain.ai.repository;

import com.moaft.domain.ai.entity.AiAnalysisJob;
import com.moaft.domain.ai.entity.AnalysisJobStatus;
import com.moaft.domain.ai.entity.AnalysisType;
import com.moaft.domain.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("local")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/[^?]+(?:[?].*)?")
class AiAnalysisJobRepositoryTest {

    @Autowired
    private AiAnalysisJobRepository repository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void savesAndFindsPendingAnalysisJob() {
        User user = insertUser();
        LocalDateTime requestedAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        AiAnalysisJob job = BeanUtils.instantiateClass(AiAnalysisJob.class);
        ReflectionTestUtils.setField(job, "user", user);
        ReflectionTestUtils.setField(job, "analysisType", AnalysisType.PRODUCTION);
        ReflectionTestUtils.setField(job, "requestedAt", requestedAt);

        Long jobId = repository.saveAndFlush(job).getId();
        assertThat(jobId).isNotNull();
        entityManager.clear();

        assertThat(repository.findById(jobId)).hasValueSatisfying(savedJob -> {
            assertThat(savedJob.getUser().getId()).isEqualTo(user.getId());
            assertThat(savedJob.getAnalysisType()).isEqualTo(AnalysisType.PRODUCTION);
            assertThat(savedJob.getStatus()).isEqualTo(AnalysisJobStatus.PENDING);
            assertThat(savedJob.getRequestedAt()).isEqualTo(requestedAt);
        });
    }

    private User insertUser() {
        String fixtureId = UUID.randomUUID().toString();
        String username = "repo" + fixtureId.substring(0, 6);
        jdbcTemplate.update("""
                INSERT INTO users (username, nickname, social_provider, oauth_id, created_at, updated_at)
                VALUES (?, ?, 'GOOGLE', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, username, "repo-test", fixtureId);
        Long userId = jdbcTemplate.queryForObject("SELECT id FROM users WHERE username = ?", Long.class, username);
        return entityManager.getReference(User.class, userId);
    }
}
