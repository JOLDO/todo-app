package com.todo.todo_xml.todo

import androidx.lifecycle.SavedStateHandle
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
class TodoDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle, //val 혹은 var이 없으면 뷰모델 생성시 한번만 읽어옴
    private val todoRepository: TodoRepository,
) : ViewModel() {

    val todoId = TodoDetailFragmentArgs.fromSavedStateHandle(savedStateHandle).todoId   //init까지만 savedStateHandle를 넣어서 사용가능하고 이후엔 불가능

    private val _state = MutableStateFlow<UiState<TodoResponse>>(UiState.Idle)
    val state: StateFlow<UiState<TodoResponse>> = _state.asStateFlow()

    private val _deleteState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val deleteState: StateFlow<UiState<Unit>> = _deleteState.asStateFlow()

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(todoRepository.getTodo(todoId))
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun delete() {
        _deleteState.value = UiState.Loading
        viewModelScope.launch {
            try {
                todoRepository.delete(todoId)
                _deleteState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _deleteState.value = UiState.Error(e.toErrorMessage())
            }
        }
    }
}
