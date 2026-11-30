package com.todo.notification;

import com.todo.notification.dto.NotificationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

@Tag(name = "Notification", description = "알람 (SSE 실시간 수신 + 기록)")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "실시간 알람 구독 (SSE)", description = """
            event: connect(연결 확인), reminder(알람). 25초마다 :ping 주석.
            재연결 시 Last-Event-ID 헤더를 보내면 그 이후 알람을 다시 받음.
            브라우저 EventSource는 헤더를 못 넣으므로 @microsoft/fetch-event-source 사용""")
    @GetMapping(value = "/subscribe", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@AuthenticationPrincipal Long userId,
                                @RequestHeader(value = "Last-Event-ID", required = false) Long lastEventId,
                                HttpServletResponse response) {
        // nginx 같은 프록시가 응답을 모아서 보내지 않도록 (실시간성 유지)
        response.setHeader("X-Accel-Buffering", "no");
        return notificationService.subscribe(userId, lastEventId);
    }

    @Operation(summary = "알람 목록", description = "최신순. 다음 페이지는 마지막 id를 beforeId로")
    @GetMapping
    public List<NotificationResponse> list(@AuthenticationPrincipal Long userId,
                                           @RequestParam(defaultValue = "false") boolean unread,
                                           @RequestParam(required = false) Long beforeId,
                                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notificationService.list(userId, unread, beforeId, size);
    }

    @Operation(summary = "안 읽은 알람 수 (배지용)")
    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal Long userId) {
        return Map.of("count", notificationService.unreadCount(userId));
    }

    @Operation(summary = "읽음 처리")
    @PatchMapping("/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return notificationService.markRead(userId, id);
    }

    @Operation(summary = "전체 읽음 처리")
    @PatchMapping("/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal Long userId) {
        return Map.of("updated", notificationService.markAllRead(userId));
    }

    @Operation(summary = "알람 삭제")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        notificationService.delete(userId, id);
        return ResponseEntity.noContent().build();
    }
}
