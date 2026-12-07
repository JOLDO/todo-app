package com.todo.todo_xml.user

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
class MyPageViewModel @Inject constructor(
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<UserResponse>>(UiState.Idle)
    val state: StateFlow<UiState<UserResponse>> = _state.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message.asSharedFlow()

    private val _loggedOut = MutableSharedFlow<Unit>()
    val loggedOut: SharedFlow<Unit> = _loggedOut.asSharedFlow()

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(userRepository.getMe())
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun updateNickname(nickname: String) {
        val user = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(userRepository.updateProfile(nickname))
                _message.emit("닉네임을 변경했습니다.")
            } catch (e: Exception) {
                _state.value = UiState.Success(user)
                _message.emit(e.toErrorMessage())
            }
        }
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        val user = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                userRepository.changePassword(currentPassword, newPassword)
                _message.emit("비밀번호를 변경했습니다. 다시 로그인하세요.")
                _loggedOut.emit(Unit)
            } catch (e: Exception) {
                _state.value = UiState.Success(user)
                _message.emit(e.toErrorMessage())
            }
        }
    }

    fun withdraw(password: String) {
        val user = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                userRepository.withdraw(password)
                _message.emit("탈퇴했습니다.")
                _loggedOut.emit(Unit)
            } catch (e: Exception) {
                _state.value = UiState.Success(user)
                _message.emit(e.toErrorMessage())
            }
        }
    }
}
