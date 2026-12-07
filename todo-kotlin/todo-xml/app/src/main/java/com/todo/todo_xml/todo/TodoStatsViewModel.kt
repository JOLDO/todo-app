package com.todo.todo_xml.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.todo.todo_xml.base.UiState
import com.todo.todo_xml.network.toErrorMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TodoStatsViewModel @Inject constructor(
    private val todoRepository: TodoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<TodoStatsResponse>>(UiState.Idle)
    val state: StateFlow<UiState<TodoStatsResponse>> = _state.asStateFlow()

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(todoRepository.getStats())
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }
}
