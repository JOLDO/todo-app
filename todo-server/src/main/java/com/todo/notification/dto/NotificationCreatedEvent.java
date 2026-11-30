package com.todo.notification.dto;

// 알람이 DB에 저장됐다는 이벤트. 커밋 후에 SSE로 전송 (롤백된 알람이 사용자에게 가는 일 방지)
public record NotificationCreatedEvent(Long userId, NotificationResponse notification) {
}
