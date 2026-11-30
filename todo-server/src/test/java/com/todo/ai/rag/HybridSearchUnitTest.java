package com.todo.ai.rag;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HybridSearchUnitTest {

    @Test
    @DisplayName("토큰화(Nori): 조사/어미/동사 제거, 명사·영어·숫자만, 불용어 제거, 복합어는 나눔")
    void tokenize() {
        assertThat(KeywordSearch.tokenize("치과 관련 일정 있어?")).containsExactly("치과");
        assertThat(KeywordSearch.tokenize("강남에서 있는 일정")).containsExactly("강남");
        assertThat(KeywordSearch.tokenize("블루핸즈에서 엔진오일을")).contains("엔진", "오일").doesNotContain("에서", "을");
        assertThat(KeywordSearch.tokenize("KE1203 비행기")).contains("ke", "1203", "비행기");
        assertThat(KeywordSearch.tokenize("아이유 콘서트는 언제야")).containsExactly("아이유", "콘서트");
        assertThat(KeywordSearch.tokenize("찾아줘 보여줘")).isEmpty();
        assertThat(KeywordSearch.tokenize("   ")).isEmpty();
    }

    @Test
    @DisplayName("RRF: 양쪽 모두 상위인 문서가 1등, 한쪽에만 있어도 포함")
    void reciprocalRankFusion() {
        List<Long> vector = List.of(1L, 2L, 3L);
        List<Long> keyword = List.of(2L, 4L);

        List<Long> fused = HybridSearchService.fuse(vector, keyword, 5);

        assertThat(fused.getFirst()).isEqualTo(2L);              // 벡터 2위 + 키워드 1위
        assertThat(fused).containsExactlyInAnyOrder(1L, 2L, 3L, 4L);
        assertThat(HybridSearchService.fuse(vector, keyword, 2)).hasSize(2);
    }
}
