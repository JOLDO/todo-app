package com.todo.todo;

import com.todo.common.BusinessException;
import com.todo.support.IntegrationTest;
import com.todo.todo.dto.PriorityCount;
import com.todo.todo.dto.TodoStatsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 할일 통계 (QueryDSL group by + 동적 기간 조건, 실제 MariaDB)
 */
@IntegrationTest
class TodoStatsIT {

    private static final LocalDateTime DAY1 = LocalDateTime.of(2030, 1, 10, 9, 0);
    private static final LocalDateTime DAY2 = DAY1.plusDays(1);

    @Autowired
    TodoRepository todoRepository;
    @Autowired
    TodoService todoService;

    long userId;

    // 내 할일: DAY1 [중요도5 완료, 중요도5 미완료], DAY2 [중요도3 완료] + 다른 사람 할일 1개
    @BeforeEach
    void setUp() {
        userId = 700_000L + ThreadLocalRandom.current().nextInt(100_000);
        Todo done5 = todo(userId, DAY1, 5);
        done5.complete();
        Todo done3 = todo(userId, DAY2, 3);
        done3.complete();
        todoRepository.saveAll(List.of(done5, todo(userId, DAY1, 5), done3, todo(userId + 1, DAY1, 5)));
    }

    @Test
    @DisplayName("기간 없음 → 내 할일 전체를 중요도별로 집계 (중요도 높은 순, 남의 할일 제외)")
    void countByPriorityWithoutPeriod() {
        assertThat(todoRepository.countByPriority(userId, null, null)).containsExactly(
                new PriorityCount(5, 2L, 1L),
                new PriorityCount(3, 1L, 1L));
    }

    @Test
    @DisplayName("기간 있음 → 그 기간과 겹치는 할일만 집계")
    void countByPriorityWithPeriod() {
        assertThat(todoRepository.countByPriority(userId, DAY2.minusHours(1), null))   // from만: DAY2만 해당
                .containsExactly(new PriorityCount(3, 1L, 1L));
        assertThat(todoRepository.countByPriority(userId, null, DAY1.plusHours(2)))    // to만: DAY1만 해당
                .containsExactly(new PriorityCount(5, 2L, 1L));
    }

    @Test
    @DisplayName("서비스 → 합계와 완료율 계산 (3개 중 2개 완료 = 66.7%)")
    void stats() {
        TodoStatsResponse stats = todoService.stats(userId, null, null);

        assertThat(stats.total()).isEqualTo(3);
        assertThat(stats.completed()).isEqualTo(2);
        assertThat(stats.completionRate()).isEqualTo(66.7);
        assertThat(stats.byPriority()).hasSize(2);
    }

    @Test
    @DisplayName("할일이 없으면 0개, 완료율 0.0 (0으로 나누지 않음) / to가 from보다 앞이면 에러")
    void emptyAndInvalidRange() {
        TodoStatsResponse empty = todoService.stats(userId, DAY1.plusYears(1), null);
        assertThat(empty.total()).isZero();
        assertThat(empty.completionRate()).isZero();

        assertThatThrownBy(() -> todoService.stats(userId, DAY2, DAY1))
                .isInstanceOf(BusinessException.class);
    }

    private static Todo todo(long userId, LocalDateTime start, int priority) {
        return Todo.create(userId, "통계 테스트", null, start, start.plusHours(1), priority, null, TodoSource.MANUAL);
    }
}
