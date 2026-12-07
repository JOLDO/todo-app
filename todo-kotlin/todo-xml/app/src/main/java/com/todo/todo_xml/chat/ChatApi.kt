package com.todo.todo_xml.chat

import com.todo.todo_xml.todo.TodoResponse
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Streaming

interface ChatApi {
    @Streaming
    @POST("api/chat/stream")
    suspend fun stream(@Body request: ChatRequest): ResponseBody

    @POST("api/chat/actions/{id}/confirm")
    suspend fun confirm(@Path("id") id: String): ConfirmResponse

    @GET("api/chat/conversations")
    suspend fun getConversations(): List<ConversationResponse>

    @GET("api/chat/conversations/{id}")
    suspend fun getMessages(@Path("id") id: String): List<ChatMessageResponse>

    @DELETE("api/chat/conversations/{id}")
    suspend fun deleteConversation(@Path("id") id: String)
}

data class ChatRequest(
    val conversationId: String?,
    val message: String,
)

data class ChatReply(
    val conversationId: String,
    val reply: String,
    val changedTodos: List<TodoResponse>,
    val deletedTodoIds: List<Long>,
    val pendingActions: List<PendingActionResponse>,
    val remaining: Long,
)

data class PendingActionResponse(
    val id: String,
    val type: String,
    val targetId: Long,
    val summary: String,
    val expiresAt: String,
)

data class ConfirmResponse(
    val deletedTodoIds: List<Long>,
)

data class ConversationResponse(
    val id: String,
    val title: String,
    val createdAt: String,
    val updatedAt: String,
)

data class ChatMessageResponse(
    val role: String,
    val text: String,
)
