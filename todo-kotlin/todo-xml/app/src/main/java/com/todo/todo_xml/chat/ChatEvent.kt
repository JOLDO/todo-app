package com.todo.todo_xml.chat

sealed interface ChatEvent {
    data class Start(val conversationId: String, val remaining: Long) : ChatEvent
    data class Tool(val name: String, val label: String) : ChatEvent
    data class Delta(val text: String) : ChatEvent
    data class Done(val reply: ChatReply) : ChatEvent
    data class Error(val code: String, val message: String) : ChatEvent
}
