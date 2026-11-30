package com.todo.ai.rag;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 하이브리드 검색 = 벡터(의미) + 키워드(정확한 단어)를 RRF로 합침
 * - 벡터: "치아 관련" → 스케일링 (단어가 달라도 의미로 찾음), 고유명사/짧은 단어엔 약함
 * - 키워드: "블루핸즈" → 엔진오일 예약 (정확히 일치), 다른 표현엔 약함
 * - RRF(Reciprocal Rank Fusion): 점수 = Σ 1/(k + 순위). 두 검색의 점수 단위(유사도 vs 일치 수)가 달라도 순위만으로 공정하게 합침
 *   양쪽에서 모두 상위면 크게 올라감. k=60은 원 논문(Cormack 2009) 기본값
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HybridSearchService {

    static final int RRF_K = 60;
    private static final int CANDIDATES_PER_SIDE = 10;  //후보 10개

    public enum Mode { VECTOR, KEYWORD, HYBRID }

    private final TodoEmbeddingService embeddingService;
    private final KeywordSearch keywordSearch;
    private final RagProperties properties;

    public List<Long> search(Long userId, String query) {
        return search(userId, query, properties.searchMode(), properties.topK());
    }

    public List<Long> search(Long userId, String query, Mode mode, int topK) {
        return switch (mode) {
            case VECTOR -> embeddingService.search(userId, query, topK);    //벡터만 볼땐 properties에 저장된 topk만큼, 즉5
            case KEYWORD -> keywordSearch.search(userId, query, topK);  //키워드만 볼때 5
            case HYBRID -> fuse(embeddingService.search(userId, query, CANDIDATES_PER_SIDE),    //퓨전은 10개씩 고른후 5개로 추림
                    keywordSearch.search(userId, query, CANDIDATES_PER_SIDE), topK);
        };
    }

    static List<Long> fuse(List<Long> vectorRanked, List<Long> keywordRanked, int topK) {
        Map<Long, Double> scores = new HashMap<>();
        addRanks(scores, vectorRanked);
        addRanks(scores, keywordRanked);
        return scores.entrySet().stream()   //scores의 엔트리를 순회
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed()   //점수 내림차순
                        .thenComparing(Map.Entry.comparingByKey())) //점수가 같으면 키가 오름차순
                .limit(topK)
                .map(Map.Entry::getKey) //키를 빼내서
                .toList();  //리스트로
    }

    private static void addRanks(Map<Long, Double> scores, List<Long> ranked) {
        for (int i = 0; i < ranked.size(); i++) {
            scores.merge(ranked.get(i), 1.0 / (RRF_K + i + 1), Double::sum);    //같은 id가 존재한다면 value를 합해서 합쳐라
        }
    }
}
