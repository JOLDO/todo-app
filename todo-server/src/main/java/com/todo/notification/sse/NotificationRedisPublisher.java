package com.todo.notification.sse;

import com.todo.notification.dto.NotificationCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class NotificationRedisPublisher {

    // 채널 하나에 userId를 담아 보냄 (사용자마다 채널을 만들면 접속/해제 때마다 구독을 바꿔야 함)
    public static final String CHANNEL = "todo:notifications";

    private final StringRedisTemplate redisTemplate;
    private final JsonMapper jsonMapper;

    public void publish(NotificationCreatedEvent event) {
        redisTemplate.convertAndSend(CHANNEL, jsonMapper.writeValueAsString(event));    //채널에 이벤트를 넣어보냄
    }
}
