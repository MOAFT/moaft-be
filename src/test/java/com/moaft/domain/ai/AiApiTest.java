package com.moaft.domain.ai;

import com.moaft.domain.ai.dto.AiAnalysisDto;
import com.moaft.domain.material.enums.MaterialType;
import com.moaft.domain.record.enums.RecordType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.security.Principal;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("external")
@EnabledIfEnvironmentVariable(named = "GEMINI_API_KEY", matches = "\\S+")
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = "jdbc:mysql://(?:localhost|127[.]0[.]0[.]1):[0-9]+/[^?]+(?:[?].*)?")
public class AiApiTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final String fixtureId = UUID.randomUUID().toString();

    @Test
    @DisplayName("제작 과정과 변화 과정의 AI 분석 요청 및 결과 조회 API")
    void requestAiAnalysis() throws Exception {

        // 1. 임시 데이터 입력
        long userId = insertUser();
        long recordId = insertProductionDraft(userId, "AI를 활용한 지역 책 축제 포스터 제작");

        String prompt = """
                사용자: 가을에 열리는 지역 책 축제의 세로형 포스터 시안을 만들어줘. A3 인쇄를 가정하고,
                아래쪽 중앙에 두꺼운 책이 펼쳐져 있는 장면을 그려줘. 책의 양쪽 페이지에서 작은 골목과
                동네 서점, 은행나무가 종이 모형처럼 솟아오르게 해줘. 은행잎 몇 장은 페이지 밖으로
                흩날리게 하고, 오른쪽 골목에는 책을 든 아이와 보호자를 작게 배치해줘. 색은 아이보리,
                겨자색, 짙은 녹색을 중심으로 쓰고, 종이 결이 보이는 따뜻한 수채화 느낌을 살려줘.
                포스터 위쪽 3분의 1에는 나중에 제목을 넣을 수 있도록 밝은 여백을 남겨줘.

                ChatGPT: 펼친 책을 중심으로 서점과 은행나무가 솟아오르는 세로형 시안을 만들었어요.
                아래쪽에 삽화를 배치하고 위쪽에는 밝은 종이 질감이 드러나는 여백을 남겼어요.

                사용자: 첫 시안에서는 서점과 나무가 비슷한 크기라서 장면의 중심이 잘 안 보여.
                왼쪽 서점의 크기를 지금보다 25% 정도 키우고, 창문 안에 작은 주황색 조명을 켜줘.
                오른쪽 은행나무는 한 그루만 남겨서 실루엣이 분명하게 보이게 해줘. 아이와 보호자는
                서점 쪽으로 걸어가도록 방향을 바꿔줘. 특히 펼친 책의 윤곽이 사람이나 나무에
                가려지지 않도록 책 앞쪽 가장자리에 여유를 남겨줘. 제목을 위한 위쪽 여백은 유지해줘.

                ChatGPT: 왼쪽 서점을 확대하고 창문에 주황빛을 더했어요. 오른쪽에는 은행나무 한 그루를
                남겼고, 인물들이 서점 쪽으로 향하도록 조정했어요. 책의 앞쪽 모서리도 잘 보이게 정리했어요.

                사용자: 구도는 좋아졌는데 전체가 노랗게 보여서 인쇄하면 요소가 뭉쳐 보일 것 같아.
                바탕은 연한 크림색으로 밝히고, 서점 지붕과 책 표지는 짙은 녹색으로 바꿔 대비를 줘.
                겨자색은 은행잎에만 집중해서 사용해줘. 위쪽 여백으로 날아가는 잎은 세 장 정도만 남기고,
                나머지 잎은 책 주변에 모아줘. 종이 질감은 삽화 안에만 선명하게 남기고, 제목이 들어갈
                배경은 매끈하게 정리해줘. 서점과 인물의 위치는 지금 구도를 유지해줘.

                ChatGPT: 배경을 밝히고 지붕과 책 표지에 짙은 녹색을 적용했어요. 은행잎은 책 주변에
                모으고 위쪽에는 세 장만 남겼어요. 제목 영역의 종이 결도 옅게 조정했어요.

                사용자: 마지막으로 Figma에서 행사명과 일정을 직접 넣을 수 있게 이미지에 글자는 그리지 말아줘.
                제목은 위쪽 가운데에 두 줄로, 날짜와 장소는 아래에 한 줄씩 배치할 예정이야. 포스터 가장자리
                12mm 안쪽에는 서점이나 인물 같은 중요한 요소가 들어가지 않게 조정해줘. 위쪽 제목 영역에서는
                잎 세 장을 왼쪽 모서리 쪽으로 살짝 옮겨 중앙을 비워줘. 삽화의 수채화 질감과 크림색 배경,
                초록색 지붕, 주황색 창문은 유지한 상태로 세로형 최종 이미지를 만들어줘.

                ChatGPT: 글자가 없는 세로형 최종 이미지를 만들었어요. 위쪽 중앙과 하단에 텍스트 공간을
                확보했고, 책과 서점, 인물은 가장자리에서 안쪽으로 배치했어요.
                """;

        jdbc.update("""
                INSERT INTO record_material (record_id, material_type, material_role, text_content, display_order)
                VALUES (?, 'TEXT', 'AI_INPUT', ?, 0), (?, 'TEXT', 'FINAL_OUTPUT', ?, 1)
                """, recordId, prompt, recordId,
                "펼친 책에서 동네 서점과 은행나무가 솟아오르는, 제목과 일정을 추가할 수 있는 세로형 수채화 포스터");

        // 2. AI 데이터 분석 (AI 분석 요청 및 결과 조회 API")
        Principal owner = () -> Long.toString(userId);
        var accepted = mockMvc.perform(post("/api/v1/records/{record_id}/ai-analyses", recordId).principal(owner))
                .andExpect(status().isAccepted())
                .andReturn().getResponse();
        JsonNode job = objectMapper.readTree(accepted.getContentAsByteArray());
        long analysisId = job.path("analysis_id").asLong();
        assertThat(analysisId).isPositive();
        assertThat(job.path("record_id").asLong()).isEqualTo(recordId);
        assertThat(job.path("status").asString()).isEqualTo("PENDING");

        // 3. AI 분석 상태 조회 API로 완료 여부 확인 (AI 분석 상태 조회 API)
        String statusPath = accepted.getHeader("Location");
        assertThat(statusPath).isEqualTo("/api/v1/ai-analyses/" + analysisId);
        awaitCompletion(statusPath, owner);

        // 4. AI 분석 결과가 DB에 저장되었는지 확인
        String savedResult = jdbc.queryForObject("""
                SELECT result_data FROM ai_analysis_job
                WHERE id = ? AND record_id = ? AND user_id = ? AND status = 'DONE' AND completed_at IS NOT NULL
                """, String.class, analysisId, recordId, userId);
        assertThat(savedResult).isNotBlank();
        JsonNode result = objectMapper.readTree(savedResult);
        assertThat(result.path("title").asString()).isNotBlank();
        assertThat(result.path("hash_tags").size()).isEqualTo(5);
        assertThat(result.path("specific_category").asString()).isNotBlank();
        assertThat(result.path("steps").size()).isPositive();

        // 5. 후보 조회 API에서 결과를 받아 기존 형식으로 출력 (AI 분석 결과 후보 조회 API)
        var candidates = mockMvc.perform(get(statusPath + "/candidates").principal(owner))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        JsonNode candidatesResult = objectMapper.readTree(candidates.getContentAsByteArray());
        assertThat(candidatesResult).isEqualTo(result);

        System.out.printf("%n=== AI 분석 후보 조회 결과 (기록 ID %d, 분석 ID %d) ===%n", recordId, analysisId);
        var productionResult = objectMapper.treeToValue(candidatesResult, AiAnalysisDto.ProductionResult.class);
        AiAnalysisTestOutput.printProduction(productionResult);

        // 6. 변화 과정 초안을 DB에 넣고 제작 과정의 제목과 단계, 첫 후보의 프롬프트를 참조로 저장
        String variationShareKey = UUID.randomUUID().toString();
        jdbc.update("""
                INSERT INTO record (
                    user_id, record_type, result_type, description, status, share_key, created_at, updated_at
                ) VALUES (?, 'VARIATION', 'IMAGE', ?, 'DRAFT', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, userId, "가을 책 축제 포스터를 겨울 야간 행사 포스터로 변형", variationShareKey);
        long variationRecordId = jdbc.queryForObject("SELECT id FROM record WHERE share_key = ?",
                Long.class, variationShareKey);

        var reference = new AiAnalysisDto.ReferenceRecord(productionResult.title(), productionResult.steps().stream()
                .map(AiApiTest::toReferenceStep)
                .toList());
        jdbc.update("""
                INSERT INTO record_reference (target_record_id, source_record_id, snapshot_data, referenced_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """, variationRecordId, recordId, objectMapper.writeValueAsString(reference));

        String variationPrompt = """
                사용자: 앞에서 만든 가을 지역 책 축제 포스터를 겨울 야간 행사 버전으로 바꿔줘.
                펼친 책에서 동네 서점과 골목이 솟아오르는 구도와 세로형 비율은 유지해줘. 은행나무는
                가지에 눈이 쌓인 나무로 바꾸고, 흩날리는 은행잎 자리에 작고 성긴 눈송이를 넣어줘.
                배경은 해가 진 직후처럼 짙은 남색으로 바꾸되, 서점 창문의 주황빛이 눈 위에 번져
                원래 포스터의 따뜻함이 느껴지게 해줘. 위쪽 중앙은 행사 제목을 넣을 공간으로 남겨줘.

                ChatGPT: 펼친 책과 서점의 구도를 유지하면서 남색 저녁 하늘과 눈 쌓인 나무를 적용했어요.
                주황빛이 창문 아래의 눈을 비추도록 했고, 제목을 넣을 상단 공간을 남겼어요.

                사용자: 눈송이가 인물과 책 앞쪽까지 너무 많이 겹쳐 보여. 앞쪽의 눈송이는 줄이고
                눈 위에 난 발자국으로 인물이 서점으로 향하는 방향을 보여줘. 서점 창문은 더 밝게 하되,
                책의 바깥 윤곽이 사라지지 않도록 페이지 가장자리에 은은한 푸른 반사광을 추가해줘.
                행사 일정은 Figma에서 직접 배치할 거라 하단도 깨끗하게 비워서 최종 시안을 만들어줘.

                ChatGPT: 인물 주변의 눈송이를 덜어내고 서점으로 이어지는 발자국을 추가했어요.
                창문 조명과 책 가장자리의 푸른 반사광을 조정하고, 제목과 일정 영역을 비워 뒀어요.
                """;
        jdbc.update("""
                INSERT INTO record_material (record_id, material_type, material_role, text_content, display_order)
                VALUES (?, 'TEXT', 'AI_INPUT', ?, 0), (?, 'TEXT', 'FINAL_OUTPUT', ?, 1)
                """, variationRecordId, variationPrompt, variationRecordId,
                "눈 쌓인 골목과 주황빛 서점 창문을 담은 겨울 야간 책 축제 포스터");

        // 7. 변화 과정 초안으로 AI 분석 요청
        var variationAccepted = mockMvc.perform(
                        post("/api/v1/records/{record_id}/ai-analyses", variationRecordId).principal(owner))
                .andExpect(status().isAccepted())
                .andReturn().getResponse();
        JsonNode variationJob = objectMapper.readTree(variationAccepted.getContentAsByteArray());
        long variationAnalysisId = variationJob.path("analysis_id").asLong();
        assertThat(variationAnalysisId).isPositive().isNotEqualTo(analysisId);
        assertThat(variationJob.path("record_id").asLong()).isEqualTo(variationRecordId);
        assertThat(variationJob.path("status").asString()).isEqualTo("PENDING");

        // 8. 변화 과정 분석 상태 조회 API로 완료 여부 확인
        String variationStatusPath = variationAccepted.getHeader("Location");
        assertThat(variationStatusPath).isEqualTo("/api/v1/ai-analyses/" + variationAnalysisId);
        awaitCompletion(variationStatusPath, owner);

        // 9. 변화 과정 분석 결과와 실제 분석에 사용한 제작 과정 참조를 DB에서 확인
        String savedVariation = jdbc.queryForObject("""
                SELECT result_data FROM ai_analysis_job
                WHERE id = ? AND record_id = ? AND user_id = ? AND analysis_type = 'VARIATION'
                  AND status = 'DONE' AND completed_at IS NOT NULL
                """, String.class, variationAnalysisId, variationRecordId, userId);
        assertThat(savedVariation).isNotBlank();
        JsonNode variationResult = objectMapper.readTree(savedVariation);
        assertThat(variationResult.path("title").asString()).isNotBlank();
        assertThat(variationResult.path("hash_tags").size()).isEqualTo(5);
        assertThat(variationResult.path("specific_category").asString()).isNotBlank();
        assertThat(variationResult.path("variations").size()).isPositive();

        String variationRequest = jdbc.queryForObject("SELECT request_data FROM ai_analysis_job WHERE id = ?",
                String.class, variationAnalysisId);
        var savedRequest = objectMapper.readValue(variationRequest, AiAnalysisDto.Request.class);
        assertThat(savedRequest.referenceRecord()).isEqualTo(reference);

        // 10. 변화 과정 후보 조회 API 응답을 DB 결과와 비교하고 출력
        var variationCandidates = mockMvc.perform(get(variationStatusPath + "/candidates").principal(owner))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        JsonNode variationCandidatesResult = objectMapper.readTree(variationCandidates.getContentAsByteArray());
        assertThat(variationCandidatesResult).isEqualTo(variationResult);

        System.out.printf("%n=== 변화 과정 후보 조회 결과 (기록 ID %d, 분석 ID %d) ===%n",
                variationRecordId, variationAnalysisId);
        System.out.println(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(variationCandidatesResult));
    }

    @Test
    @DisplayName("실패한 AI 분석 재시도 및 결과 조회 API")
    void retryFailedAiAnalysis() throws Exception {
        // 1. 임시 초안과 원래 분석 입력을 담은 FAILED 작업을 DB에 미리 넣는다.
        long userId = insertUser();
        String description = "동네 독립서점의 야간 독서 모임 포스터 제작";
        long recordId = insertProductionDraft(userId, description);
        String prompt = """
                사용자: 동네 독립서점의 야간 독서 모임을 알리는 세로형 포스터를 만들어줘.
                짙은 남색 바탕에 펼친 책과 그 위를 비추는 작은 탁상등을 수채화로 그려줘.
                상단은 제목, 하단은 모임 시간과 장소가 들어가도록 여백을 남겨줘.

                ChatGPT: 화면 아래쪽에 책과 조명을 배치하고 상단과 하단에 여백을 뒀어요.

                사용자: 책이 어두운 바탕과 섞여 보여. 책 표지의 윤곽을 연한 하늘색으로 밝히고,
                전등의 주황빛은 책 위에만 모아줘. 포스터의 고요한 분위기와 글자 영역은 유지해줘.

                ChatGPT: 책 표지를 하늘색으로 밝히고 따뜻한 조명이 페이지에 집중되도록 조정했어요.
                """;
        var originalRequest = new AiAnalysisDto.Request(RecordType.PRODUCTION, "IMAGE", null,
                description, List.of(new AiAnalysisDto.Material(MaterialType.TEXT, prompt)),
                "펼친 책과 탁상등을 담은 수채화 독서 모임 포스터", null);
        jdbc.update("""
                INSERT INTO ai_analysis_job (
                    user_id, record_id, analysis_type, status, attempt_count, request_data,
                    error_message, requested_at, completed_at
                ) VALUES (?, ?, 'PRODUCTION', 'FAILED', 1, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, userId, recordId, objectMapper.writeValueAsString(originalRequest), "첫 분석 시도 실패");
        long analysisId = jdbc.queryForObject("""
                SELECT id FROM ai_analysis_job WHERE user_id = ? AND record_id = ? AND status = 'FAILED'
                """, Long.class, userId, recordId);

        // 2. 같은 분석 ID로 재시도 API를 호출하고 두 번째 시도가 접수됐는지 확인한다. (AI 분석 재시도 API)
        Principal owner = () -> Long.toString(userId);
        var accepted = mockMvc.perform(post("/api/v1/ai-analyses/{analysis_id}/retry", analysisId).principal(owner))
                .andExpect(status().isAccepted())
                .andReturn().getResponse();
        JsonNode job = objectMapper.readTree(accepted.getContentAsByteArray());
        assertThat(job.path("analysis_id").asLong()).isEqualTo(analysisId);
        assertThat(job.path("record_id").asLong()).isEqualTo(recordId);
        assertThat(job.path("status").asString()).isEqualTo("PENDING");
        assertThat(job.path("attempt_count").asInt()).isEqualTo(2);

        // 3. AI 분석 상태 조회 API로 재시도 완료 여부를 확인한다.
        String statusPath = accepted.getHeader("Location");
        assertThat(statusPath).isEqualTo("/api/v1/ai-analyses/" + analysisId);
        awaitCompletion(statusPath, owner);

        // 4. 기존 작업에 재시도 결과가 저장되고 이전 오류 메시지가 지워졌는지 확인한다.
        String savedResult = jdbc.queryForObject("""
                SELECT result_data FROM ai_analysis_job
                WHERE id = ? AND record_id = ? AND user_id = ? AND status = 'DONE' AND attempt_count = 2
                  AND completed_at IS NOT NULL AND error_message IS NULL
                """, String.class, analysisId, recordId, userId);
        assertThat(savedResult).isNotBlank();
        JsonNode result = objectMapper.readTree(savedResult);
        assertThat(result.path("title").asString()).isNotBlank();
        assertThat(result.path("hash_tags").size()).isEqualTo(5);
        assertThat(result.path("specific_category").asString()).isNotBlank();
        assertThat(result.path("steps").size()).isPositive();

        // 5. 후보 조회 API 응답을 DB 결과와 비교하고 기존 형식으로 출력한다.
        var candidates = mockMvc.perform(get(statusPath + "/candidates").principal(owner))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        JsonNode candidatesResult = objectMapper.readTree(candidates.getContentAsByteArray());
        assertThat(candidatesResult).isEqualTo(result);

        System.out.printf("%n=== AI 분석 재시도 후보 조회 결과 (기록 ID %d, 분석 ID %d) ===%n", recordId, analysisId);
        AiAnalysisTestOutput.printProduction(
                objectMapper.treeToValue(candidatesResult, AiAnalysisDto.ProductionResult.class));
    }

    private long insertUser() {
        jdbc.update("""
                INSERT INTO users (username, nickname, social_provider, oauth_id, created_at, updated_at)
                VALUES (?, 'ai-test', 'GOOGLE', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, "ai" + fixtureId.substring(0, 8), fixtureId);
        return jdbc.queryForObject("SELECT id FROM users WHERE social_provider = 'GOOGLE' AND oauth_id = ?",
                Long.class, fixtureId);
    }

    private long insertProductionDraft(long userId, String description) {
        jdbc.update("""
                INSERT INTO record (
                    user_id, record_type, result_type, description, status, share_key, created_at, updated_at
                ) VALUES (?, 'PRODUCTION', 'IMAGE', ?, 'DRAFT', ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
                """, userId, description, fixtureId);
        return jdbc.queryForObject("SELECT id FROM record WHERE share_key = ?", Long.class, fixtureId);
    }

    private static AiAnalysisDto.ReferenceStep toReferenceStep(AiAnalysisDto.ProductionStep step) {
        List<String> prompts = Optional.ofNullable(step.candidates())
                .filter(candidates -> !candidates.isEmpty())
                .map(List::getFirst)
                .map(AiAnalysisDto.Candidate::productionDescriptions)
                .stream()
                .flatMap(List::stream)
                .filter(Objects::nonNull)
                .map(AiAnalysisDto.ProductionDescription::prompts)
                .filter(StringUtils::hasText)
                .toList();
        return new AiAnalysisDto.ReferenceStep(step.name(), prompts, step.intermediateResults());
    }

    private void awaitCompletion(String statusPath, Principal owner) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
        JsonNode job;
        do {
            var response = mockMvc.perform(get(statusPath).principal(owner))
                    .andExpect(status().isOk())
                    .andReturn().getResponse();
            job = objectMapper.readTree(response.getContentAsByteArray());
            String jobStatus = job.path("status").asString();
            if ("SUCCEEDED".equals(jobStatus)) {
                return;
            }
            assertThat(jobStatus).as("분석 작업 응답: %s", job).isIn("PENDING", "RUNNING");
            Thread.sleep(200);
        } while (System.nanoTime() < deadline);
        throw new AssertionError("90초 안에 AI 분석이 완료되지 않았습니다. 마지막 응답: " + job);
    }

    @AfterEach
    void deleteDraft() {
        jdbc.update("DELETE FROM users WHERE social_provider = 'GOOGLE' AND oauth_id = ?", fixtureId);
    }
}
