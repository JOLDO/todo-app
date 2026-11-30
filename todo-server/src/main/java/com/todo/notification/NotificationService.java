package com.todo.notification;

import com.todo.common.BusinessException;
import com.todo.common.ErrorCode;
import com.todo.notification.dto.NotificationResponse;
import com.todo.notification.sse.NotificationSseListener;
import com.todo.notification.sse.SseEmitterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

    private static final int MAX_REPLAY = 100;

    private final NotificationRepository notificationRepository;
    private final SseEmitterRegistry registry;

    /**
     * SSE 구독. 먼저 등록하고 나서 놓친 알람을 재전송 → 그 사이에 온 알람도 유실 없음
     * (드물게 같은 알람이 두 번 갈 수 있으므로 클라이언트는 id로 중복 제거)
     */
    public SseEmitter subscribe(Long userId, Long lastEventId) {
        SseEmitter emitter = registry.register(userId);

        // 연결 직후 한 번 보내야 클라이언트가 연결 성공을 알고, 일부 프록시의 응답 대기도 풀림
        registry.send(userId, emitter, SseEmitter.event().name("connect").data("connected"));

        if (lastEventId != null) {  //재 연결시 끊긴 동안 놓친 알람을 다시 보내줌
            for (Notification n : notificationRepository.findByUserIdAndIdGreaterThanOrderByIdAsc(
                    userId, lastEventId, Limit.of(MAX_REPLAY))) {
                registry.send(userId, emitter, SseEmitter.event()
                        .name(NotificationSseListener.EVENT_NAME)
                        .id(String.valueOf(n.getId()))
                        .data(NotificationResponse.from(n)));
            }
        }
        return emitter;
    }

    public List<NotificationResponse> list(Long userId, boolean unreadOnly, Long beforeId, int size) {
        return notificationRepository.findPage(userId, unreadOnly, beforeId, Limit.of(size)).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification notification = findOwned(userId, notificationId);
        notification.markRead();
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId);
    }

    @Transactional
    public void delete(Long userId, Long notificationId) {
        notificationRepository.delete(findOwned(userId, notificationId));
    }

    private Notification findOwned(Long userId, Long notificationId) {
        return notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOTIFICATION_NOT_FOUND));
    }
}
