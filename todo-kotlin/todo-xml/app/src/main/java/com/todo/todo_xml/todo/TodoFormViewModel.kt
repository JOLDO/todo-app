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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class TodoFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val todoRepository: TodoRepository,
) : ViewModel() {

    private val todoId = TodoFormFragmentArgs.fromSavedStateHandle(savedStateHandle).todoId
    val isEdit = todoId != -1L  //수정이면 id를 받아오니깐 -1이 아니어야 한다.

    var startAt: LocalDateTime? = null
    var endAt: LocalDateTime? = null

    private val _loadState = MutableStateFlow<UiState<TodoResponse>>(UiState.Idle)
    val loadState: StateFlow<UiState<TodoResponse>> = _loadState.asStateFlow()

    private val _saveState = MutableStateFlow<UiState<Unit>>(UiState.Idle)
    val saveState: StateFlow<UiState<Unit>> = _saveState.asStateFlow()

    init {
        if (isEdit) load()
    }

    private fun load() {
        _loadState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val todo = todoRepository.getTodo(todoId)
                startAt = LocalDateTime.parse(todo.startAt)
                endAt = LocalDateTime.parse(todo.endAt)
                _loadState.value = UiState.Success(todo)
            } catch (e: Exception) {
                _loadState.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun save(title: String, content: String, priority: Int, remindMinutesBefore: Int?) {
        val start = startAt
        val end = endAt
        if (start == null || end == null) {
            _saveState.value = UiState.Error("시작 시간과 끝 시간을 선택하세요.")
            return
        }
        val request = TodoRequest(
            title = title,
            content = content.ifBlank { null },
            startAt = start.format(FORMATTER),
            endAt = end.format(FORMATTER),
            priority = priority,
            remindMinutesBefore = remindMinutesBefore,
        )
        _saveState.value = UiState.Loading
        viewModelScope.launch {
            try {
                if (isEdit) todoRepository.update(todoId, request) else todoRepository.create(request)
                _saveState.value = UiState.Success(Unit)
            } catch (e: Exception) {
                _saveState.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    companion object {
        private val FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
    }
}
