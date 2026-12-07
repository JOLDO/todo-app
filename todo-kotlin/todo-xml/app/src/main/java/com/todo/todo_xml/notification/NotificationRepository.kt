package com.todo.todo_xml.notification

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepository @Inject constructor(
    private val notificationApi: NotificationApi,
) {
    private val _unreadCount = MutableStateFlow(0L)
    val unreadCount: StateFlow<Long> = _unreadCount.asStateFlow()

    private val _newNotification = MutableSharedFlow<Unit>()
    val newNotification: SharedFlow<Unit> = _newNotification.asSharedFlow()

    suspend fun notifyNewNotification() {
        _newNotification.emit(Unit)
    }

    suspend fun refreshUnreadCount() {
        _unreadCount.value = notificationApi.getUnreadCount().count
    }

    suspend fun getNotifications(): List<NotificationResponse> = notificationApi.getNotifications()

    suspend fun markRead(id: Long): NotificationResponse = notificationApi.markRead(id)

    suspend fun markAllRead() {
        notificationApi.markAllRead()
    }

    suspend fun delete(id: Long) {
        notificationApi.delete(id)
    }
}
