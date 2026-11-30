package com.moaft.domain.ai.controller;

import com.moaft.domain.ai.AiAnalysisTestOutput;
import com.moaft.domain.ai.dto.AiAnalysisDto;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1",
        "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
})
@ActiveProfiles("local")
@Tag("external")
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = "\\S+")
class AiAnalysisApiIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsProductionAnalysisOverHttp() throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/ai/analysis"))
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {
                          "record_type": "PRODUCTION",
                          "result_type": "IMAGE",
                          "category": "이미지",
                          "work_summary": "지역 책 축제 포스터 제작",
                          "materials": [{
                            "type": "TEXT",
                            "content": "Gemini로 책이 펼쳐진 구도의 초안을 잡고, Figma에서 파스텔 수채화 느낌의 배경과 행사 제목을 배치했다."
                          }],
                          "final_result": "지역 책 축제 홍보용 파스텔 수채화 포스터"
                        }
                        """))
                .build();

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as("HTTP response body: %s", response.body()).isEqualTo(200);

            JsonNode result = objectMapper.readTree(response.body());
            assertThat(result.path("title").asString(null)).isNotBlank();
            assertThat(result.path("hash_tags").isArray()).isTrue();
            assertThat(result.path("hash_tags").size()).isEqualTo(5);
            assertThat(result.path("specific_category").asString(null)).isNotBlank();
            assertThat(result.path("steps").isArray()).isTrue();
            assertThat(result.path("steps").size()).isPositive();
            assertThat(result.path("steps").get(0).path("name").asString(null)).isNotBlank();

            AiAnalysisTestOutput.printProduction(objectMapper.treeToValue(result, AiAnalysisDto.ProductionResult.class));
        }
    }
}
