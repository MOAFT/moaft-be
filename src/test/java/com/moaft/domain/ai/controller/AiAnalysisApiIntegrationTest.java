package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.AiAnalysisTestOutput;
import com.moaft.domain.ai.dto.AiAnalysisDto;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.Principal;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.jpa.hibernate.ddl-auto=none"
})
@ActiveProfiles("local")
@Tag("external")
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = "\\S+")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/[^?]+(?:[?].*)?")
class AiAnalysisApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TestIdentity identity;

    private String fixtureId;
    private long recordId;

    @BeforeEach
    void insertDraft() {
        fixtureId = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO users (username, nickname, social_provider, oauth_id, created_at, updated_at)
                VALUES (?, 'ai-test', 'GOOGLE', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "ai" + fixtureId.substring(0, 8), fixtureId);
        Long userId = jdbc.queryForObject("SELECT id FROM users WHERE oauth_id = ?", Long.class, fixtureId);
        identity.userId.set(userId);

        jdbc.update("""
                INSERT INTO record (
                    user_id, record_type, result_type, description, share_key, created_at, updated_at
                ) VALUES (?, 'PRODUCTION', 'IMAGE', ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, userId, "지역 책 축제 포스터 제작", fixtureId);
        recordId = jdbc.queryForObject("SELECT id FROM record WHERE share_key = ?", Long.class, fixtureId);
        jdbc.update("""
                INSERT INTO record_material (record_id, material_type, material_role, text_content)
                VALUES (?, 'TEXT', 'AI_INPUT', ?), (?, 'TEXT', 'FINAL_OUTPUT', ?)
                """, recordId,
                "Gemini로 책이 펼쳐진 구도의 초안을 잡고, Figma에서 파스텔 수채화 느낌의 배경과 행사 제목을 배치했다.",
                recordId, "지역 책 축제 홍보용 파스텔 수채화 포스터");
    }

    @AfterEach
    void deleteDraftAndJobs() {
        identity.userId.set(null);
        jdbc.update("DELETE FROM users WHERE social_provider = 'GOOGLE' AND oauth_id = ?", fixtureId);
    }

    @Test
    void submitsDraftAndReturnsStoredAnalysisCandidatesOverHttp() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> accepted = client.send(
                    request("/api/v1/records/" + recordId + "/ai-analyses")
                            .POST(HttpRequest.BodyPublishers.noBody())
                            .build(), HttpResponse.BodyHandlers.ofString());
            assertThat(accepted.statusCode()).as("response: %s", accepted.body()).isEqualTo(202);
            JsonNode job = objectMapper.readTree(accepted.body());
            assertThat(job.path("record_id").asLong()).isEqualTo(recordId);
            assertThat(job.path("status").asString()).isEqualTo("PENDING");
            String statusPath = accepted.headers().firstValue("Location").orElseThrow();
            assertThat(statusPath).endsWith("/" + job.path("analysis_id").asLong());

            awaitCompletion(client, statusPath);
            HttpResponse<String> candidates = client.send(request(statusPath + "/candidates").GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertThat(candidates.statusCode()).as("response: %s", candidates.body()).isEqualTo(200);
            JsonNode result = objectMapper.readTree(candidates.body());
            assertThat(result.path("title").asString(null)).isNotBlank();
            assertThat(result.path("hash_tags").size()).isEqualTo(5);
            assertThat(result.path("specific_category").asString(null)).isNotBlank();
            assertThat(result.path("steps").size()).isPositive();
            AiAnalysisTestOutput.printProduction(objectMapper.treeToValue(result, AiAnalysisDto.ProductionResult.class));
        }
    }

    private void awaitCompletion(HttpClient client, String statusPath) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
        String lastResponse;
        do {
            HttpResponse<String> response = client.send(request(statusPath).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            lastResponse = response.body();
            assertThat(response.statusCode()).as("response: %s", lastResponse).isEqualTo(200);
            String status = objectMapper.readTree(lastResponse).path("status").asString();
            if ("SUCCEEDED".equals(status)) {
                return;
            }
            assertThat(status).as("response: %s", lastResponse).isIn("PENDING", "RUNNING");
            Thread.sleep(200);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("AI analysis did not complete: " + lastResponse);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class LocalAuthentication {

        @Bean
        TestIdentity testIdentity() {
            return new TestIdentity();
        }

        @Bean
        Filter authenticatedTestUser(TestIdentity identity) {
            return (request, response, chain) -> {
                Long userId = identity.userId.get();
                chain.doFilter(new HttpServletRequestWrapper((HttpServletRequest) request) {
                    @Override
                    public Principal getUserPrincipal() {
                        return userId == null ? null : () -> userId.toString();
                    }
                }, response);
            };
        }
    }

    static class TestIdentity {
        private final AtomicReference<Long> userId = new AtomicReference<>();
    }
}
