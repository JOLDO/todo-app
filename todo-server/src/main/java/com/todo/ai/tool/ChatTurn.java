package com.todo.ai.tool;

import com.todo.ai.action.dto.PendingActionResponse;
import com.todo.todo.dto.TodoResponse;
import org.springframework.ai.chat.model.ToolContext;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * 채팅 요청 1번 동안 도구들이 공유하는 정보 (ToolContext로 전달, LLM에는 안 보임, 외부 MCP 서버로도 안 보냄 - McpConfig)
 * - userId / conversationId: 서버가 넣음 → LLM이 다른 사람 id를 지어내도 소용없음
 * - startedAt: 확인 절차에서 "이번 요청에서 만든 확인 요청은 이번 요청에서 실행 불가" 판단용
 * - toolCalls: 도구 호출 횟수 (무한 루프 / 비용 폭주 방지, GuardedToolCallback)
 * - changed / deleted / pendingActions: 응답에 실어서 프론트가 화면 갱신, 확인 버튼 표시
 */
public final class ChatTurn {

    public static final String KEY = "chatTurn";

    private final Long userId;
    private final String conversationId;
    private final LocalDateTime startedAt;
    private final AtomicInteger toolCalls = new AtomicInteger();
    private final Map<Long, TodoResponse> changed = new LinkedHashMap<>();
    private final List<Long> deleted = new ArrayList<>();
    private final List<PendingActionResponse> pendingActions = new ArrayList<>();   // 한 턴에 삭제 요청이 여러 개일 수 있음
    // 스트리밍 응답에서 "날씨 확인 중" 같은 진행 상태를 보내기 위한 통로 (일반 응답에선 아무것도 안 함)
    private volatile Consumer<String> toolStartListener = name -> {
    };

    public ChatTurn(Long userId, String conversationId, LocalDateTime startedAt) {
        this.userId = userId;
        this.conversationId = conversationId;
        this.startedAt = startedAt;
    }

    public static ChatTurn from(ToolContext toolContext) {
        if (toolContext == null || !(toolContext.getContext().get(KEY) instanceof ChatTurn turn)) { //toolcontext에 chatTurn
            throw new IllegalStateException("ToolContext에 ChatTurn이 없습니다.");
        }
        return turn;
    }

    public Long userId() {
        return userId;
    }

    public String conversationId() {
        return conversationId;
    }

    public LocalDateTime startedAt() {
        return startedAt;
    }

    public void onToolStart(Consumer<String> listener) {
        this.toolStartListener = listener;
    }

    public void notifyToolStart(String toolName) {  //MCP tool이름과 TodoTools에 정의된 함수이름을 챗응답 스트리밍으로 받을때 tool이벤트에 알림
        try {
            toolStartListener.accept(toolName); //툴이름으로 스트림 응답에 툴 이벤트 제공
        } catch (RuntimeException ignored) {
            // 진행 상태 알림 실패가 도구 실행을 막으면 안 됨
        }
    }

    public int incrementToolCalls() {
        return toolCalls.incrementAndGet(); //tool호출 횟수 1회 추가 후 반환
    }

    public int toolCalls() {
        return toolCalls.get();
    }

    // 같은 할일을 여러 번 바꾸면 마지막 상태만
    public synchronized void recordChanged(TodoResponse todo) { //각 id의 todo의 최종 변경을 링크드맵(순서가 있는 맵)에 남김
        changed.remove(todo.id());  //링크드맵이라 순서가 있는데 먼저 한 일은 먼저되게 순서를 만들려고 remove를 넣어 순서를 지킨다.
        changed.put(todo.id(), todo);
    }

    public synchronized void recordDeleted(Long todoId) {
        changed.remove(todoId);
        deleted.add(todoId);
    }

    public synchronized void recordPendingAction(PendingActionResponse action) {
        pendingActions.add(action);
    }

    public synchronized List<TodoResponse> changedTodos() {
        return new ArrayList<>(changed.values());
    }

    public synchronized List<Long> deletedTodoIds() {
        return List.copyOf(deleted);
    }

    public synchronized List<PendingActionResponse> pendingActions() {
        return List.copyOf(pendingActions);
    }

    // ToolContext는 Map이라 이 한 줄로 만들어 줌
    public Map<String, Object> asToolContext() {
        return Map.of(KEY, this);
    }
}
