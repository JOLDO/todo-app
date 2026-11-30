package com.todo.ai;

import com.todo.ai.dto.ChatMessageResponse;
import com.todo.ai.dto.ChatReply;
import com.todo.ai.dto.ChatRequest;
import com.todo.ai.dto.ConversationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "Chat", description = "AI 챗봇 (대화로 할일 관리)")
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @Operation(summary = "챗봇에게 메시지 보내기",
            description = "conversationId 없으면 새 대화. 응답의 changedTodos = 이번에 생성/수정/완료된 할일")
    @PostMapping
    public ChatReply chat(@AuthenticationPrincipal Long userId, @Valid @RequestBody ChatRequest request) {
        return chatService.chat(userId, request);
    }

    @Operation(summary = "챗봇에게 메시지 보내기 (스트리밍, SSE)", description = """
            event: start {conversationId, remaining(오늘 남은 채팅 횟수)} → tool {name, label} / delta {text} 반복 → done {POST /api/chat 응답과 같음}
            실패 시 event: error {code, message}. 한도 초과/남의 대화 등 시작 전 오류는 일반 JSON 에러.
            POST라서 브라우저 EventSource 대신 @microsoft/fetch-event-source 사용""")
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Object>> chatStream(@AuthenticationPrincipal Long userId,
                                                    @Valid @RequestBody ChatRequest request,
                                                    HttpServletResponse response) {
        response.setHeader("X-Accel-Buffering", "no");   // 프록시가 모아서 보내지 않도록
        return chatService.chatStream(userId, request);
    }

    @Operation(summary = "확인 대기 작업 실행 (앱의 [확인] 버튼)", description = "응답: 처리된 할일 id 목록")
    @PostMapping("/actions/{id}/confirm")
    public Map<String, List<Long>> confirm(@AuthenticationPrincipal Long userId, @PathVariable String id) {
        return Map.of("deletedTodoIds", chatService.confirmAction(userId, id));
    }

    @Operation(summary = "내 대화 목록 (최근 50개)")
    @GetMapping("/conversations")
    public List<ConversationResponse> conversations(@AuthenticationPrincipal Long userId) {
        return chatService.conversations(userId);
    }

    @Operation(summary = "대화 내용 (최근 메시지)")
    @GetMapping("/conversations/{id}")
    public List<ChatMessageResponse> messages(@AuthenticationPrincipal Long userId, @PathVariable String id) {
        return chatService.messages(userId, id);
    }

    @Operation(summary = "대화 삭제")
    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable String id) {
        chatService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
