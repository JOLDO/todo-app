package com.todo.ai.rag;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param topK                검색 결과 최대 개수
 * @param similarityThreshold 코사인 유사도 하한 (0~1). 낮으면 엉뚱한 결과, 높으면 놓침 → 10단계 평가로 튜닝
 * @param reindexOnStartup    true: 앱 시작 시 모든 할일 다시 임베딩 (임베딩 모델을 바꿨을 때) / false: 빠진 것만
 * @param searchMode          searchTodos 도구가 쓰는 방식 (VECTOR / KEYWORD / HYBRID), 근거는 ./gradlew ragEval
 */
@ConfigurationProperties(prefix = "rag")
public record RagProperties(int topK, double similarityThreshold, boolean reindexOnStartup,
                            HybridSearchService.Mode searchMode) {

    public RagProperties {
        if (searchMode == null) {
            searchMode = HybridSearchService.Mode.HYBRID;
        }
    }
}
