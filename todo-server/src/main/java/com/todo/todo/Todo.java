package com.todo.todo;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Objects;

// 검증(끝 > 시작)과 알람 시각 계산은 엔티티 안에서 → API로 만들든 챗봇으로 만들든 규칙이 같음
@Entity
@Table(name = "todo", indexes = {
        @Index(name = "idx_todo_user_start", columnList = "user_id, start_at"),   // 기간 조회(where절에서 사용되는 컬럼)
        @Index(name = "idx_todo_remind", columnList = "notified, remind_at")      // 알람 스케줄러
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Todo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // User 엔티티 연관관계 대신 id만 보관: 소유자 확인만 하면 되고 불필요한 조인/지연로딩이 없음
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(name = "end_at", nullable = false)
    private LocalDateTime endAt;

    // 1(낮음) ~ 5(매우 중요)
    @Column(nullable = false)
    private int priority;

    // 시작 몇 분 전에 알람? null이면 알람 없음
    @Column(name = "remind_minutes_before")
    private Integer remindMinutesBefore;

    // startAt - remindMinutesBefore. 스케줄러가 이 값으로 조회
    @Column(name = "remind_at")
    private LocalDateTime remindAt;

    // 알람을 이미 보냈는지 (중복 발송 방지)
    @Column(nullable = false)
    private boolean notified;

    @Column(nullable = false)
    private boolean completed;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TodoSource source;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public static Todo create(Long userId, String title, String content, LocalDateTime startAt, LocalDateTime endAt,
                              int priority, Integer remindMinutesBefore, TodoSource source) {
        Todo todo = new Todo();
        todo.userId = userId;
        todo.source = source;
        todo.apply(title, content, startAt, endAt, priority, remindMinutesBefore);
        return todo;
    }

    /** 전체 수정(PUT). 시작 시간이나 알람 분이 바뀌어 알람 시각이 달라지면 다시 알람 대상이 됨 */
    public void update(String title, String content, LocalDateTime startAt, LocalDateTime endAt,
                       int priority, Integer remindMinutesBefore) {
        apply(title, content, startAt, endAt, priority, remindMinutesBefore);
    }

    // 스케줄러가 알람을 처리했음 (보냈거나, 완료/종료된 일정이라 건너뜀)
    public void markNotified() {
        this.notified = true;
    }

    public void complete() {
        this.completed = true;
    }

    public void incomplete() {
        this.completed = false;
    }

    private void apply(String title, String content, LocalDateTime startAt, LocalDateTime endAt,
                       int priority, Integer remindMinutesBefore) {
        if (!endAt.isAfter(startAt)) {
            throw new BusinessException(ErrorCode.TODO_INVALID_TIME);
        }
        if (priority < 1 || priority > 5) {
            throw new BusinessException(ErrorCode.TODO_INVALID_PRIORITY);
        }
        if (remindMinutesBefore != null && remindMinutesBefore < 0) {
            throw new BusinessException(ErrorCode.TODO_INVALID_REMIND);
        }

        this.title = title.trim();
        this.content = content;
        this.startAt = startAt;
        this.endAt = endAt;
        this.priority = priority;
        this.remindMinutesBefore = remindMinutesBefore;

        LocalDateTime newRemindAt = remindMinutesBefore == null ? null : startAt.minusMinutes(remindMinutesBefore);
        if (!Objects.equals(this.remindAt, newRemindAt)) {
            this.remindAt = newRemindAt;
            this.notified = false;
        }
    }
}
