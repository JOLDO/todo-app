package com.todo.todo_xml

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todo.todo_xml.auth.AuthRepository
import com.todo.todo_xml.base.UiState
import com.todo.todo_xml.device.DeviceRepository
import com.todo.todo_xml.network.TokenStore
import com.todo.todo_xml.network.toErrorMessage
import com.todo.todo_xml.notification.NotificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository,
    private val deviceRepository: DeviceRepository,
    tokenStore: TokenStore, //뷰모델 시작시에만 한번 읽어옴(로드까지만 쓸수 있음)
): ViewModel() {

    val sessionExpired = tokenStore.expired //갱신 실패 신호

    val unreadCount: StateFlow<Long> = notificationRepository.unreadCount

    fun markNotificationRead(id: Long) {
        viewModelScope.launch {
            try {
                notificationRepository.markRead(id) //해당 알림을 읽음으로 바꿈
                notificationRepository.refreshUnreadCount() //안읽은 알림갯수 계산
            } catch (e: Exception) {
            }
        }
    }

    fun refreshUnreadCount() {
        viewModelScope.launch {
            try {
                notificationRepository.refreshUnreadCount()
            } catch (e: Exception) {
            }
        }
    }

    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun logout() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                try {
                    deviceRepository.unregister()
                } catch (e: Exception) {
                }
                authRepository.logout()
                _state.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }
}