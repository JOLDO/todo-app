package com.todo.notification.dto;

import com.todo.notification.Notification;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long todoId,
        String title,
        String message,
        LocalDateTime remindAt,
        boolean read,
        LocalDateTime sentAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getTodoId(), n.getTitleSnapshot(), n.getMessage(),
                n.getRemindAt(), n.isRead(), n.getSentAt());
    }
}
