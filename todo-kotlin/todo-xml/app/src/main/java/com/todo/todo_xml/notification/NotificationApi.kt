package com.todo.todo_xml.notification

import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {
    @GET("api/notifications")
    suspend fun getNotifications(@Query("size") size: Int = 100): List<NotificationResponse>

    @GET("api/notifications/unread-count")
    suspend fun getUnreadCount(): UnreadCountResponse

    @PATCH("api/notifications/{id}/read")
    suspend fun markRead(@Path("id") id: Long): NotificationResponse

    @PATCH("api/notifications/read-all")
    suspend fun markAllRead()

    @DELETE("api/notifications/{id}")
    suspend fun delete(@Path("id") id: Long)
}

data class NotificationResponse(
    val id: Long,
    val todoId: Long?,
    val title: String,
    val message: String,
    val remindAt: String,
    val read: Boolean,
    val sentAt: String,
)

data class UnreadCountResponse(
    val count: Long,
)
