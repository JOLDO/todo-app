package com.todo.notification;

import com.todo.todo.Todo;
import com.todo.todo.TodoSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReminderMessageTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 25, 15, 0);
    private final Todo todo = Todo.create(1L, "치과", null, START, START.plusHours(1), 3, 30, TodoSource.MANUAL);

    @Test
    @DisplayName("남은 시간은 설정값이 아니라 실제 남은 시간 기준")
    void minutesLeft() {
        assertThat(ReminderService.message(todo, START.minusMinutes(30))).isEqualTo("'치과' 일정이 30분 후 시작됩니다. (15:00)");
        // 늦게 만든 할일: 30분 전 알람인데 10분 남음
        assertThat(ReminderService.message(todo, START.minusMinutes(10))).isEqualTo("'치과' 일정이 10분 후 시작됩니다. (15:00)");
    }

    @Test
    @DisplayName("1분 미만은 올림해서 1분")
    void roundUp() {
        assertThat(ReminderService.message(todo, START.minusSeconds(20))).isEqualTo("'치과' 일정이 1분 후 시작됩니다. (15:00)");
    }

    @Test
    @DisplayName("시간/일 단위 표기")
    void humanize() {
        assertThat(ReminderService.message(todo, START.minusMinutes(90))).contains("1시간 30분 후");
        assertThat(ReminderService.message(todo, START.minusHours(2))).contains("2시간 후");
        assertThat(ReminderService.message(todo, START.minusDays(1))).contains("1일 후");
    }

    @Test
    @DisplayName("이미 시작했으면 진행 중")
    void started() {
        assertThat(ReminderService.message(todo, START.plusMinutes(5))).isEqualTo("'치과' 일정이 진행 중입니다. (15:00 시작)");
    }
}
