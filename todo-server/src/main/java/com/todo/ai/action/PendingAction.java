package com.todo.ai.action;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 위험한 작업(삭제)의 "확인 대기" 기록. LLM이 바로 실행하지 못하고:
 *   1) requestDeleteTodo → 이 행 생성 (5분 유효), 사용자에게 확인 질문
 *   2) 사용자가 "다음 메시지"에서 동의 → confirmAction으로 실행 (또는 앱의 확인 버튼 → REST)
 * 같은 요청 안에서 만들고 바로 실행하는 것은 서버가 막음 (createdAt < 이번 요청 시작 시각이어야 함)
 * → 프롬프트 인젝션으로 모델이 속아도, 사용자가 응답할 기회 없이 삭제되지 않음
 */
@Entity
@Table(name = "pending_action", indexes = @Index(name = "idx_pending_action_conv", columnList = "user_id, conversation_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PendingAction {

    public static final Duration TTL = Duration.ofMinutes(5);   //유지시간 5분

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // REST 버튼으로 실행하면 대화가 없을 수도 있어 null 허용
    @Column(name = "conversation_id", length = 36)
    private String conversationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PendingActionType type;

    // 대상 (DELETE_TODO면 할일 id)
    @Column(name = "target_id", nullable = false)
    private Long targetId;

    // 사용자에게 보여 줄 설명 ("'치과' 12/2(수) 10:00 삭제")
    @Column(nullable = false, length = 200)
    private String summary;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "executed_at")
    private LocalDateTime executedAt;

    public static PendingAction create(Long userId, String conversationId, PendingActionType type, Long targetId,
                                       String summary, LocalDateTime now) {
        PendingAction action = new PendingAction();
        action.id = UUID.randomUUID().toString();
        action.userId = userId;
        action.conversationId = conversationId;
        action.type = type;
        action.targetId = targetId;
        action.summary = summary.length() > 200 ? summary.substring(0, 199) + "…" : summary;
        action.createdAt = now;
        action.expiresAt = now.plus(TTL);
        return action;
    }

    public boolean isExpired(LocalDateTime now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isExecuted() {
        return executedAt != null;
    }

    public void markExecuted(LocalDateTime now) {
        this.executedAt = now;
    }
}
