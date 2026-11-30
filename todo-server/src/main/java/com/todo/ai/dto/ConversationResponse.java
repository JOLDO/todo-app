package com.todo.ai.dto;

import com.todo.ai.conversation.ChatConversation;

import java.time.LocalDateTime;

public record ConversationResponse(String id, String title, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static ConversationResponse from(ChatConversation c) {
        return new ConversationResponse(c.getId(), c.getTitle(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
