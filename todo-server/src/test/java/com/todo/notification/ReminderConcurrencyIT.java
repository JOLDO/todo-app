package com.todo.notification;

import com.todo.config.ClockConfig;
import com.todo.support.IntegrationTest;
import com.todo.todo.Todo;
import com.todo.todo.TodoRepository;
import com.todo.todo.TodoSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 서버 여러 대의 스케줄러가 동시에 돌아도 알람이 정확히 한 번만 저장되는지 (실제 MariaDB의 FOR UPDATE SKIP LOCKED)
 * 서버 대신 스레드 여러 개가 동시에 dispatchDue()를 호출
 */
@IntegrationTest
class ReminderConcurrencyIT {

    private static final int TODOS = 400;
    private static final int WORKERS = 4;

    @Autowired
    ReminderService reminderService;
    @Autowired
    TodoRepository todoRepository;
    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("스케줄러 4개가 동시에 400건 처리 → 알람 정확히 400건, 중복 0, 여러 작업자가 나눠 처리")
    void concurrentDispatchIsExactlyOnce() throws Exception {
        long userId = 900_000L + ThreadLocalRandom.current().nextInt(100_000);
        // 서버(ReminderService)는 한국 시간(ClockConfig.ZONE)으로 "지금"을 봄 → 테스트도 같은 시간대로 만들어야 함
        // (LocalDateTime.now()는 컴퓨터 시간대라, UTC인 CI에서는 9시간 어긋나 "이미 끝난 일정"으로 건너뛰어 알람이 0건이 됨)
        LocalDateTime start = LocalDateTime.now(ClockConfig.ZONE).plusMinutes(10);   // 30분 전 알람 → 이미 알람 시각 지남
        List<Todo> todos = IntStream.range(0, TODOS)
                .mapToObj(i -> Todo.create(userId, "동시성 " + i, null, start, start.plusHours(1), 3, 30, TodoSource.MANUAL))
                .toList();
        todoRepository.saveAll(todos);

        ExecutorService pool = Executors.newFixedThreadPool(WORKERS);
        CountDownLatch ready = new CountDownLatch(WORKERS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int w = 0; w < WORKERS; w++) {
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();   // 모두 같은 순간에 출발
                int processed = 0;
                int batch;
                do {
                    batch = reminderService.dispatchDue();
                    processed += batch;
                } while (batch > 0);
                return processed;
            }));
        }
        ready.await();
        go.countDown();
        List<Integer> perWorker = new ArrayList<>();
        for (Future<Integer> f : results) {
            perWorker.add(f.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();

        Integer saved = jdbcTemplate.queryForObject(
                "select count(*) from notification where user_id = ?", Integer.class, userId);
        Integer distinct = jdbcTemplate.queryForObject(
                "select count(distinct todo_id) from notification where user_id = ?", Integer.class, userId);
        Integer pending = jdbcTemplate.queryForObject(
                "select count(*) from todo where user_id = ? and notified = false", Integer.class, userId);

        System.out.println("작업자별 처리 건수: " + perWorker);
        assertThat(saved).isEqualTo(TODOS);
        assertThat(distinct).isEqualTo(TODOS);
        assertThat(pending).isZero();
        assertThat(perWorker.stream().mapToInt(Integer::intValue).sum()).isGreaterThanOrEqualTo(TODOS);
        // 잠긴 행을 기다리지 않고 건너뛰므로 일을 나눠 가짐 (FOR UPDATE만 쓰면 한 명이 끝날 때까지 나머지는 대기)
        assertThat(perWorker.stream().filter(n -> n > 0).count()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("최종 방어선: 같은 할일 + 같은 알람 시각은 DB UNIQUE 제약으로 두 번 저장 불가")
    void uniqueConstraintBlocksDuplicate() {
        LocalDateTime remindAt = LocalDateTime.now();
        Notification first = Notification.reminder(1L, 123_456L, "t", "m", remindAt, remindAt);
        Notification second = Notification.reminder(1L, 123_456L, "t", "m", remindAt, remindAt);
        jdbcTemplate.update("delete from notification where todo_id = 123456");

        notificationRepository.saveAndFlush(first);
        assertThatThrownBy(() -> notificationRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Autowired
    NotificationRepository notificationRepository;
}
