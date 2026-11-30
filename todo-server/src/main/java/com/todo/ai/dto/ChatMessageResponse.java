package com.todo.ai.dto;

// role: USER / ASSISTANT
public record ChatMessageResponse(String role, String text) {
}
