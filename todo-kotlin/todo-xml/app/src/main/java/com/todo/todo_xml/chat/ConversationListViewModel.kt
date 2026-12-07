package com.todo.todo_xml.chat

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
class ConversationListViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<UiState<List<ConversationResponse>>>(UiState.Idle)
    val state: StateFlow<UiState<List<ConversationResponse>>> = _state.asStateFlow()

    private val _error = MutableSharedFlow<String>()
    val error: SharedFlow<String> = _error.asSharedFlow()

    fun load() {
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                _state.value = UiState.Success(chatRepository.getConversations())
            } catch (e: Exception) {
                _state.value = UiState.Error(e.toErrorMessage())
            }
        }
    }

    fun delete(conversation: ConversationResponse) {
        val list = (_state.value as? UiState.Success)?.data ?: return
        _state.value = UiState.Loading
        viewModelScope.launch {
            try {
                chatRepository.deleteConversation(conversation.id)
                _state.value = UiState.Success(list - conversation)
            } catch (e: Exception) {
                _state.value = UiState.Success(list)
                _error.emit(e.toErrorMessage())
            }
        }
    }
}
