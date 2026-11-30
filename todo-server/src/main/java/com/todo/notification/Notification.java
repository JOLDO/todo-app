package com.todo.notification;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 보낸 알람 기록. 할일이 나중에 수정/삭제돼도 "그때 무슨 알람이 갔는지" 남도록 제목을 복사해 둠(titleSnapshot)
@Entity
@Table(name = "notification",
        uniqueConstraints = @UniqueConstraint(name = "uk_notification_todo_remind", columnNames = {"todo_id", "remind_at"}),
        indexes = @Index(name = "idx_notification_user_id", columnList = "user_id, id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // 할일과 관계없는 알람도 생길 수 있어서 null 허용. FK 없음(할일 삭제돼도 기록 유지)
    @Column(name = "todo_id")
    private Long todoId;

    @Column(name = "title_snapshot", nullable = false, length = 100)
    private String titleSnapshot;

    @Column(nullable = false)
    private String message;

    // UNIQUE(todo_id, remind_at): 같은 할일의 같은 알람 시각은 한 번만 저장 (중복 발송 최종 방어선)
    @Column(name = "remind_at")
    private LocalDateTime remindAt;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "sent_at", nullable = false)
    private LocalDateTime sentAt;

    public static Notification reminder(Long userId, Long todoId, String title, String message,
                                        LocalDateTime remindAt, LocalDateTime sentAt) {
        Notification notification = new Notification();
        notification.userId = userId;
        notification.todoId = todoId;
        notification.titleSnapshot = title;
        notification.message = message;
        notification.remindAt = remindAt;
        notification.sentAt = sentAt;
        return notification;
    }

    public void markRead() {
        this.read = true;
    }
}
