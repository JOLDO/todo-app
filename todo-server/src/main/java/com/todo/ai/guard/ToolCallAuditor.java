package com.todo.ai.guard;

import com.todo.ai.tool.ChatTurn;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ToolCallAuditor {

    private final ToolCallLogRepository repository;

    // 감사 로그 저장이 실패해도 사용자 요청은 계속 (로그 때문에 챗봇이 멈추지 않도록)
    public void record(ChatTurn turn, String tool, String source, String args, String result,
                       boolean success, boolean blocked, long latencyMs) {
        log.info("[tool] {} source={} userId={} success={} blocked={} {}ms",
                tool, source, turn.userId(), success, blocked, latencyMs);
        try {
            repository.save(ToolCallLog.of(turn.userId(), turn.conversationId(), tool, source, args, result,
                    success, blocked, latencyMs));  //감사 로그 추가
        } catch (RuntimeException e) {
            log.error("도구 호출 로그 저장 실패: tool={}", tool, e);
        }
    }
}
