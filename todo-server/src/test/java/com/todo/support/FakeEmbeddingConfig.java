package com.todo.support;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Ollama 없이 도는 통합 테스트용 가짜 임베딩: 글자 bigram 해시 → 1024차원 (같은 글이면 같은 벡터)
 * 검색 품질 평가(RagEvaluationTest)는 이걸 쓰지 않고 진짜 bge-m3 사용
 */
@TestConfiguration(proxyBeanMethods = false)
public class FakeEmbeddingConfig {

    static final int DIMENSIONS = 1024;

    @Bean
    @Primary
    EmbeddingModel fakeEmbeddingModel() {
        return new EmbeddingModel() {
            @Override
            public EmbeddingResponse call(EmbeddingRequest request) {
                List<Embedding> embeddings = new ArrayList<>();
                for (int i = 0; i < request.getInstructions().size(); i++) {
                    embeddings.add(new Embedding(vector(request.getInstructions().get(i)), i));
                }
                return new EmbeddingResponse(embeddings);
            }

            @Override
            public float[] embed(Document document) {
                return vector(document.getText());
            }

            @Override
            public int dimensions() {
                return DIMENSIONS;
            }
        };
    }

    static float[] vector(String text) {
        float[] v = new float[DIMENSIONS];
        byte[] bytes = (text == null ? "" : text).getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i + 1 < bytes.length; i++) {
            v[Math.floorMod(bytes[i] * 31 + bytes[i + 1], DIMENSIONS)] += 1f;
        }
        v[0] += 0.001f;   // 빈 문자열도 0벡터가 되지 않게 (코사인 거리 계산 불가 방지)
        double norm = 0;
        for (float x : v) {
            norm += x * x;
        }
        float n = (float) Math.sqrt(norm);
        for (int i = 0; i < v.length; i++) {
            v[i] /= n;
        }
        return v;
    }
}
