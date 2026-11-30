package com.todo.todo;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 엔티티 규칙만 검증하는 순수 단위 테스트 (Spring/DB 없이 빠르게)
class TodoTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 25, 15, 0);
    private static final LocalDateTime END = START.plusHours(1);

    private Todo create(Integer remindMinutesBefore) {
        return Todo.create(1L, "치과", "스케일링", START, END, 4, remindMinutesBefore, TodoSource.MANUAL);
    }

    @Test
    @DisplayName("알람 분을 주면 remindAt = 시작 - N분")
    void remindAtCalculated() {
        Todo todo = create(30);

        assertThat(todo.getRemindAt()).isEqualTo(LocalDateTime.of(2026, 11, 25, 14, 30));
        assertThat(todo.isNotified()).isFalse();
    }

    @Test
    @DisplayName("알람 분이 없으면 remindAt도 없음")
    void noRemind() {
        assertThat(create(null).getRemindAt()).isNull();
    }

    @Test
    @DisplayName("끝 시간이 시작 시간보다 앞이거나 같으면 예외")
    void invalidTime() {
        assertThatThrownBy(() -> Todo.create(1L, "t", null, START, START, 3, null, TodoSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.TODO_INVALID_TIME);
    }

    @Test
    @DisplayName("중요도가 1~5를 벗어나면 예외")
    void invalidPriority() {
        assertThatThrownBy(() -> Todo.create(1L, "t", null, START, END, 6, null, TodoSource.MANUAL))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.TODO_INVALID_PRIORITY);
    }

    @Test
    @DisplayName("알람 시각이 바뀌면 이미 보낸 알람도 다시 보낼 대상이 됨")
    void remindChangedResetsNotified() {
        Todo todo = create(30);
        ReflectionTestUtils.setField(todo, "notified", true);   // 스케줄러가 알람 보낸 상태

        todo.update("치과", "스케일링", START.plusDays(1), END.plusDays(1), 4, 30);

        assertThat(todo.getRemindAt()).isEqualTo(LocalDateTime.of(2026, 11, 26, 14, 30));
        assertThat(todo.isNotified()).isFalse();
    }

    @Test
    @DisplayName("알람 시각이 그대로면 제목만 바꿔도 알람을 다시 보내지 않음")
    void remindUnchangedKeepsNotified() {
        Todo todo = create(30);
        ReflectionTestUtils.setField(todo, "notified", true);

        todo.update("치과 (변경)", "스케일링", START, END, 5, 30);

        assertThat(todo.isNotified()).isTrue();
    }
}
