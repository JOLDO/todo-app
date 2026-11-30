package com.todo.notification.sse;

import com.todo.notification.dto.NotificationCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

/**
 * 모든 서버가 todo:notifications 채널을 구독. 받은 알람의 사용자가 이 서버에 SSE로 연결돼 있으면 전송, 아니면 무시
 * pub/sub은 "지금 듣고 있는 서버"에게만 전달(저장 안 됨) → 그 순간 아무 서버에도 연결 안 된 사용자는
 * 다음 접속 때 알람 목록 / Last-Event-ID 재전송으로 받음 (DB가 원본)
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class NotificationRedisSubscriber implements MessageListener {

    private final JsonMapper jsonMapper;
    private final NotificationSseListener sseListener;

    @Bean
    public RedisMessageListenerContainer notificationListenerContainer(RedisConnectionFactory connectionFactory) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);  // 구독(채널 듣기)에 쓸 Redis를 정하는 부분(redis 구독)
        container.addMessageListener(this, new ChannelTopic(NotificationRedisPublisher.CHANNEL));   //todo:notifications 채널에 메시지가 오면 this(onMessage)가 실행되도록 등록
        return container;
    }

    @Override
    // 메시지(알람)가 올때
    public void onMessage(Message message, byte[] pattern) {
        try {
            NotificationCreatedEvent event = jsonMapper.readValue(
                    new String(message.getBody(), StandardCharsets.UTF_8), NotificationCreatedEvent.class); //도착한 메시지(채널, 본문)에서 본문을 한글 안깨지게 NotificationCreatedEvent객체로 읽어옴
            sseListener.deliverLocally(event);  // 이 서버에 그 사용자가 SSE에 구독되어 연결돼 있으면 전송
        } catch (RuntimeException e) {
            log.error("알람 메시지 처리 실패", e);
        }
    }
}
