package com.todo.ai.guard;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 채팅 요청 1번의 비용/성능 기록: 토큰(입력/출력/캐시), 도구 호출 수, 걸린 시간, 성공 여부
// 스트리밍이 취소/실패하면 토큰은 null (부분 사용량이라 정확하지 않음)
@Entity
@Table(name = "chat_usage_log", indexes = @Index(name = "idx_chat_usage_user", columnList = "user_id, created_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChatUsageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "conversation_id", length = 36)
    private String conversationId;

    @Column(name = "input_tokens")
    private Integer inputTokens;

    @Column(name = "output_tokens")
    private Integer outputTokens;

    @Column(name = "cache_read_tokens")
    private Long cacheReadTokens;

    @Column(name = "tool_calls", nullable = false)
    private int toolCalls;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @Column(nullable = false)
    private boolean success;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static ChatUsageLog of(Long userId, String conversationId, Integer inputTokens, Integer outputTokens,
                                  Long cacheReadTokens, int toolCalls, long latencyMs, boolean success) {
        ChatUsageLog log = new ChatUsageLog();
        log.userId = userId;
        log.conversationId = conversationId;
        log.inputTokens = inputTokens;
        log.outputTokens = outputTokens;
        log.cacheReadTokens = cacheReadTokens;
        log.toolCalls = toolCalls;
        log.latencyMs = latencyMs;
        log.success = success;
        return log;
    }
}
