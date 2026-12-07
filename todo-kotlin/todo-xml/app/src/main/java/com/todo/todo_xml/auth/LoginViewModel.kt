package com.todo.todo_xml.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todo.todo_xml.base.UiState
import com.todo.todo_xml.device.DeviceRepository
import com.todo.todo_xml.network.toErrorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val deviceRepository: DeviceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val state: StateFlow<UiState<Unit>> = _state.asStateFlow()

    fun login(email: String, password: String) {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                authRepository.login(email, password)
                try {
                    deviceRepository.register() //
                } catch (e: Exception) {
                }
                _state.value = UiState.Success(Unit)    //성공은 반환을 해야 하니깐 의미없는 하나의 값인 Unit을 넣어서 반환해줌
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }
}
