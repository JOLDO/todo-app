package com.todo.todo_xml.todo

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
class TodoListViewModel @Inject constructor(
    private val todoRepository: TodoRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<List<TodoResponse>>>(UiState.Idle)
    val state: StateFlow<UiState<List<TodoResponse>>> = _state.asStateFlow()

    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error.asSharedFlow()

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(todoRepository.getTodos())
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun setCompleted(todo: TodoResponse, completed: Boolean) {
        val list = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                val updated = if (completed) todoRepository.complete(todo.id) else todoRepository.incomplete(todo.id)
                _state.value = UiState.Success(list.map { if (it.id == updated.id) updated else it })
            } catch (e: Exception) {
                _state.value = UiState.Success(list)
                _error.emit(e.toErrorMessage())
            }
        }
    }
}
