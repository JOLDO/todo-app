package com.todo.notification.sse;

import com.todo.notification.dto.NotificationCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 알람 저장이 커밋되면(AFTER_COMMIT) Redis로 발행 → 모든 서버가 받아서 자기에게 연결된 사용자에게 전송
 * 트랜잭션 안에서 바로 보내면 롤백돼도 사용자는 이미 받음
 * 서버 A의 스케줄러가 알람을 처리해도, 사용자의 SSE 연결이 서버 B에 있으면 B가 전송 (NotificationRedisSubscriber)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationSseListener {

    public static final String EVENT_NAME = "reminder";

    private final NotificationRedisPublisher publisher;
    private final SseEmitterRegistry registry;

    // (2026-12-01) 알람 전송을 FCM으로 바꾸는 중이라 SSE 전송 시작점만 꺼 둠. 다시 SSE로 보내려면 아래 주석만 풀면 됨
    // (구독 API /api/notifications/subscribe, SseEmitterRegistry, Redis pub/sub 코드는 그대로 남아 있음)
    // @TransactionalEventListener
    public void onCreated(NotificationCreatedEvent event) { // 같은 알람은 한 서버에서만 실행됨 (ReminderService 조회 때 for update skip locked로 잠금)
        try {
            publisher.publish(event);   // Redis에 발행 → 모든 서버가 받아서 각자 자기에게 SSE로 연결된 사용자에게 전송(구독의 onmessasage)
        } catch (RuntimeException e) {
            // Redis 장애: 최소한 이 서버에 연결된 사용자에게는 보냄 (DB에는 저장돼 있어 재연결 시 Last-Event-ID로도 받음)
            log.error("알람 Redis 발행 실패 → 이 서버에서만 전송: notificationId={}", event.notification().id(), e);
            deliverLocally(event);   // Redis를 못 쓰니 이 서버에 SSE로 연결된 사용자에게만 직접 보냄 (SSE 연결은 서버 메모리에 있어서, 서버가 2대면 다른 서버에 연결된 사용자는 못 받음)

        }
    }

    // 이 서버에 연결된 userId 사용자의 브라우저로 SSE 이벤트 전송 (연결 없으면 아무것도 안 함)
    // sendToUser(받을 사용자, 이벤트 이름 "reminder", 이벤트 id = 알림 id, 내용 = 알림 JSON)
    // 이벤트 id는 브라우저가 기억했다가 재연결 때 Last-Event-ID로 보냄 → 그 뒤 알림부터 다시 받음
    public void deliverLocally(NotificationCreatedEvent event) {
        registry.sendToUser(event.userId(), EVENT_NAME, String.valueOf(event.notification().id()), event.notification()); //userid인 사람한테 알림을 보냄 event.notification()내용으로
    }
}
