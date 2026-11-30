package com.todo.notification;

import com.todo.notification.sse.SseEmitterRegistry;
import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class NotificationAccountListener {

    private final NotificationRepository notificationRepository;
    private final SseEmitterRegistry registry;

    @EventListener
    public void deleteNotifications(UserWithdrawnEvent event) {
        notificationRepository.deleteAllByUserId(event.userId());
    }

    // 커밋 후: 이 서버에 열려 있는 SSE 연결 종료 (다른 서버의 연결은 재연결할 때 토큰 무효로 막힘)
    @TransactionalEventListener
    public void closeConnections(UserWithdrawnEvent event) {
        registry.closeAll(event.userId());
    }
}
