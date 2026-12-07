package com.todo.todo_xml.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todo.todo_xml.base.UiState
import com.todo.todo_xml.network.toErrorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationRepository: NotificationRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<List<NotificationResponse>>>(UiState.Idle)
    val state: StateFlow<UiState<List<NotificationResponse>>> = _state.asStateFlow()

    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error.asSharedFlow()

    init {
        viewModelScope.launch {
            notificationRepository.newNotification.collect {    //새로 알림이 생겼다고 신호 수집
                load()  //신호 호면 알림 리스트 다시 읽음
            }
        }
    }

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(notificationRepository.getNotifications())
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun markRead(notification: NotificationResponse) {
        if (notification.read) return
        val list = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val updated = notificationRepository.markRead(notification.id)
                notificationRepository.refreshUnreadCount() //하나 읽으면 다시 안읽은 수 계산
                _state.value = UiState.Success(list.map { if (it.id == updated.id) updated else it })
            } catch (e: Exception) {
                _state.value = UiState.Success(list)
                _error.emit(e.toErrorMessage())
            }
        }
    }

    fun markAllRead() {
        val list = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                notificationRepository.markAllRead()
                notificationRepository.refreshUnreadCount()
                _state.value = UiState.Success(list.map { it.copy(read = true) })
            } catch (e: Exception) {
                _state.value = UiState.Success(list)
                _error.emit(e.toErrorMessage())
            }
        }
    }

    fun delete(notification: NotificationResponse) {
        val list = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                notificationRepository.delete(notification.id)
                notificationRepository.refreshUnreadCount()
                _state.value = UiState.Success(list - notification)
            } catch (e: Exception) {
                _state.value = UiState.Success(list)
                _error.emit(e.toErrorMessage())
            }
        }
    }
}
