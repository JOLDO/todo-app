package com.todo.ai.conversation;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 대화방 목록 + 소유자. 실제 메시지는 Spring AI가 SPRING_AI_CHAT_MEMORY에 저장 (conversation_id = 이 id)
 * Spring AI 테이블의 conversation_id가 VARCHAR(36)이라 "userId:uuid"를 못 넣음 → 소유자는 여기서 확인
 */
@Entity
@Table(name = "chat_conversation", indexes = @Index(name = "idx_chat_conversation_user", columnList = "user_id, updated_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatConversation {

    private static final int TITLE_MAX = 50;

    @Id
    @Column(length = 36)
    private String id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // 첫 메시지 앞부분으로 자동 생성
    @Column(nullable = false, length = TITLE_MAX)
    private String title;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 마지막 대화 시각 (목록 정렬용)
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static ChatConversation start(Long userId, String firstMessage, LocalDateTime now) {
        ChatConversation conversation = new ChatConversation();
        conversation.id = UUID.randomUUID().toString();
        conversation.userId = userId;
        String oneLine = firstMessage.strip().replaceAll("\\s+", " ");
        conversation.title = oneLine.length() > TITLE_MAX ? oneLine.substring(0, TITLE_MAX - 1) + "…" : oneLine;
        conversation.updatedAt = now;
        return conversation;
    }

    public void touch(LocalDateTime now) {
        this.updatedAt = now;
    }
}
