package com.todo.ai.guard;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

// 챗봇 도구 호출 감사 로그: 누가, 어느 대화에서, 무슨 도구를, 어떤 인자로, 결과/성공 여부, 걸린 시간
@Entity
@Table(name = "tool_call_log", indexes = {
        @Index(name = "idx_tool_call_log_user", columnList = "user_id, created_at"),
        @Index(name = "idx_tool_call_log_conv", columnList = "conversation_id")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ToolCallLog {

    static final int MAX_TEXT = 2000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "conversation_id", length = 36)
    private String conversationId;

    @Column(nullable = false, length = 100)
    private String tool;

    // todo(우리 DB) / mcp:weather(외부)
    @Column(nullable = false, length = 50)
    private String source;

    @Column(columnDefinition = "TEXT")
    private String args;

    @Column(columnDefinition = "TEXT")
    private String result;

    @Column(nullable = false)
    private boolean success;

    // 한도 초과로 실행하지 않고 막은 호출
    @Column(nullable = false)
    private boolean blocked;

    @Column(name = "latency_ms", nullable = false)
    private long latencyMs;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static ToolCallLog of(Long userId, String conversationId, String tool, String source, String args,
                                 String result, boolean success, boolean blocked, long latencyMs) {
        ToolCallLog log = new ToolCallLog();
        log.userId = userId;
        log.conversationId = conversationId;
        log.tool = tool;
        log.source = source;
        log.args = truncate(args);
        log.result = truncate(result);
        log.success = success;
        log.blocked = blocked;
        log.latencyMs = latencyMs;
        return log;
    }

    private static String truncate(String text) {   //텍스트 말줄임
        return text == null || text.length() <= MAX_TEXT ? text : text.substring(0, MAX_TEXT) + "…(생략)";
    }
}
