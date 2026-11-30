package com.todo.todo.dto;

import com.todo.todo.Todo;
import com.todo.todo.TodoSource;

import java.time.LocalDateTime;

public record TodoResponse(
        Long id,
        String title,
        String content,
        LocalDateTime startAt,
        LocalDateTime endAt,
        int priority,
        Integer remindMinutesBefore,
        LocalDateTime remindAt,
        boolean completed,
        TodoSource source,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static TodoResponse from(Todo todo) {
        return new TodoResponse(
                todo.getId(),
                todo.getTitle(),
                todo.getContent(),
                todo.getStartAt(),
                todo.getEndAt(),
                todo.getPriority(),
                todo.getRemindMinutesBefore(),
                todo.getRemindAt(),
                todo.isCompleted(),
                todo.getSource(),
                todo.getCreatedAt(),
                todo.getUpdatedAt());
    }
}
