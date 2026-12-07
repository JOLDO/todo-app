package com.todo.todo_xml.chat

data class ChatMessage(
    val id: Long,
    val isMine: Boolean,
    val text: String,
    val toolLabel: String? = null,
    val pendingActions: List<PendingActionResponse> = emptyList(),
)
