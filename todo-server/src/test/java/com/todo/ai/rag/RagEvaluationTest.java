package com.todo.ai.rag;

import com.todo.support.TestcontainersConfig;
import com.todo.todo.Todo;
import com.todo.todo.TodoRepository;
import com.todo.todo.TodoSource;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * 검색 품질 평가: 벡터 / 키워드 / 하이브리드의 Recall@5, MRR (src/test/resources/rag-eval.json)
 * - 진짜 임베딩(로컬 Ollama bge-m3) 필요 → 기본 test에서 제외(@Tag("rag")), 실행: ./gradlew ragEval
 * - 결과: build/reports/rag-eval.md
 *
 * Recall@5: 정답 중 상위 5개 안에 들어온 비율 / MRR: 첫 정답 순위의 역수 평균 (1등이면 1, 2등이면 0.5)
 */
@Tag("rag")
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)   // 가짜 임베딩(FakeEmbeddingConfig) 없이 진짜 Ollama 사용
class RagEvaluationTest {

    private static final int K = 5;
    private static final double[] THRESHOLDS = {0.0, 0.3, 0.4, 0.45, 0.5, 0.55, 0.6};

    @Autowired
    TodoRepository todoRepository;
    @Autowired
    TodoEmbeddingService embeddingService;
    @Autowired
    HybridSearchService searchService;
    @Autowired
    JsonMapper jsonMapper;

    record Question(String query, Set<Long> answers, String type) {
    }

    record Score(double recall, double mrr) {
    }

    @Test
    void evaluate() throws Exception {
        assumeTrue(ollamaReachable(), "Ollama(localhost:11434)가 꺼져 있어 평가 생략");

        JsonNode data = jsonMapper.readTree(new ClassPathResource("rag-eval.json").getInputStream());
        long userId = 700_000L + new Random().nextInt(100_000);
        List<Long> ids = new ArrayList<>();
        LocalDateTime start = LocalDateTime.of(2026, 12, 1, 10, 0);
        for (JsonNode t : data.get("todos")) {
            Todo todo = todoRepository.save(Todo.create(userId, t.get("title").asString(), t.get("content").asString(),
                    start, start.plusHours(1), 3, null, TodoSource.MANUAL));
            embeddingService.index(todo);   // 이벤트(비동기) 대신 바로 임베딩
            ids.add(todo.getId());
        }
        List<Question> questions = new ArrayList<>();
        for (JsonNode q : data.get("questions")) {
            Set<Long> answers = new HashSet<>();
            q.get("answers").forEach(a -> answers.add(ids.get(a.asInt() - 1)));
            questions.add(new Question(q.get("query").asString(), answers, q.get("type").asString()));
        }

        StringBuilder report = new StringBuilder("# RAG 검색 평가\n\n")
                .append("- 할일 ").append(ids.size()).append("건, 질문 ").append(questions.size())
                .append("개, 임베딩 bge-m3, 벡터 유사도 하한 ").append(currentThreshold()).append("\n\n")
                .append("## 방식별 (전체 / 유형별 Recall@5)\n\n")
                .append("| 방식 | Recall@5 | MRR | semantic | keyword | mixed |\n|---|---|---|---|---|---|\n");

        Map<HybridSearchService.Mode, Score> overall = new EnumMap<>(HybridSearchService.Mode.class);
        for (HybridSearchService.Mode mode : HybridSearchService.Mode.values()) {
            Map<String, List<Score>> byType = new HashMap<>();
            List<Score> all = new ArrayList<>();
            for (Question q : questions) {
                Score s = score(searchService.search(userId, q.query(), mode, K), q.answers());
                all.add(s);
                byType.computeIfAbsent(q.type(), k -> new ArrayList<>()).add(s);
            }
            Score avg = average(all);
            overall.put(mode, avg);
            report.append("| ").append(mode).append(" | ").append(fmt(avg.recall())).append(" | ").append(fmt(avg.mrr()))
                    .append(" | ").append(fmt(average(byType.get("semantic")).recall()))
                    .append(" | ").append(fmt(average(byType.get("keyword")).recall()))
                    .append(" | ").append(fmt(average(byType.get("mixed")).recall())).append(" |\n");
        }

        report.append("\n## 벡터 유사도 하한 튜닝 (VECTOR 단독)\n\n| 하한 | Recall@5 | MRR | 평균 결과 수 |\n|---|---|---|---|\n");
        for (double threshold : THRESHOLDS) {
            List<Score> all = new ArrayList<>();
            int returned = 0;
            for (Question q : questions) {
                List<Long> hits = embeddingService.search(userId, q.query(), K, threshold);
                returned += hits.size();
                all.add(score(hits, q.answers()));
            }
            Score avg = average(all);
            report.append("| ").append(threshold).append(" | ").append(fmt(avg.recall())).append(" | ")
                    .append(fmt(avg.mrr())).append(" | ").append(fmt((double) returned / questions.size())).append(" |\n");
        }

        report.append("\n## 질문별 (HYBRID 상위 5개 안의 정답 수)\n\n| 질문 | 유형 | VECTOR | KEYWORD | HYBRID |\n|---|---|---|---|---|\n");
        for (Question q : questions) {
            report.append("| ").append(q.query()).append(" | ").append(q.type());
            for (HybridSearchService.Mode mode : HybridSearchService.Mode.values()) {
                List<Long> hits = searchService.search(userId, q.query(), mode, K);
                long found = hits.stream().filter(q.answers()::contains).count();
                report.append(" | ").append(found).append("/").append(Math.min(q.answers().size(), K));
            }
            report.append(" |\n");
        }

        Path out = Path.of("build/reports/rag-eval.md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, report);
        System.out.println(report);

        // 하이브리드는 적어도 각 단독 방식보다 크게 나쁘면 안 됨 (회귀 감지용 느슨한 기준)
        Score hybrid = overall.get(HybridSearchService.Mode.HYBRID);
        assertThat(hybrid.recall()).isGreaterThanOrEqualTo(overall.get(HybridSearchService.Mode.VECTOR).recall() - 0.05);
        assertThat(hybrid.recall()).isGreaterThanOrEqualTo(overall.get(HybridSearchService.Mode.KEYWORD).recall() - 0.05);
    }

    private static Score score(List<Long> hits, Set<Long> answers) {
        long found = hits.stream().limit(K).filter(answers::contains).count();
        double recall = (double) found / Math.min(answers.size(), K);
        double rr = 0;
        for (int i = 0; i < Math.min(hits.size(), K); i++) {
            if (answers.contains(hits.get(i))) {
                rr = 1.0 / (i + 1);
                break;
            }
        }
        return new Score(recall, rr);
    }

    private static Score average(List<Score> scores) {
        if (scores == null || scores.isEmpty()) {
            return new Score(0, 0);
        }
        return new Score(scores.stream().mapToDouble(Score::recall).average().orElse(0),
                scores.stream().mapToDouble(Score::mrr).average().orElse(0));
    }

    private double currentThreshold() {
        return embeddingService.currentThreshold();
    }

    private static String fmt(double v) {
        return String.format("%.3f", v);
    }

    private static boolean ollamaReachable() {
        try {
            HttpResponse<Void> response = HttpClient.newHttpClient().send(
                    HttpRequest.newBuilder(URI.create("http://localhost:11434/api/tags")).timeout(Duration.ofSeconds(2)).build(),
                    HttpResponse.BodyHandlers.discarding());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }
}
