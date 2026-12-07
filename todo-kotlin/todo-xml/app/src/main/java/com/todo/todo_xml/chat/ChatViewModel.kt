package com.todo.todo_xml.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _sending = MutableStateFlow(false)
    val sending: StateFlow<Boolean> = _sending.asStateFlow()

    private val _toast = MutableSharedFlow<String>()
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private var conversationId: String? = null
    private var nextId = 0L

    fun send(text: String) {    //내 메시지를 보내면 ai봇 메시지 하나가 응답으로 옴
        if (text.isBlank() || _sending.value) return
        val myMessage = ChatMessage(id = nextId++, isMine = true, text = text)
        val botMessage = ChatMessage(id = nextId++, isMine = false, text = "")
        _messages.value = _messages.value + myMessage + botMessage
        _sending.value = true

        viewModelScope.launch { //collect는 suspend함수라 suspend함수이거나 코루틴에서 사용가능
            try {
                chatRepository.stream(ChatRequest(conversationId, text)).collect { event -> //처음 conversationId가 null로 해서 메시지를 보내면 응답으로 start 이벤트로 새로운 conversationId를 받아옴(새로운 채팅창이 만들어짐)
                    when (event) {
                        is ChatEvent.Start -> conversationId = event.conversationId
                        is ChatEvent.Tool -> updateMessage(botMessage.id) { it.copy(toolLabel = event.label) }  //해당 봇메시지 id의 ChatMessage의 toolLabel(대화버블의 위의 뭐하는중인지) 값을 변경함
                        is ChatEvent.Delta -> updateMessage(botMessage.id) { it.copy(text = it.text + event.text) } //text 대화버블의 대화내용을 점점 이어붙임
                        is ChatEvent.Done -> updateMessage(botMessage.id) { it.copy(text = event.reply.reply, toolLabel = null, pendingActions = event.reply.pendingActions) }   //done일때 서버가 델타를 이어붙인 최종 답(reply)을 text에 넣고, toolLabel을 지움
                        is ChatEvent.Error -> updateMessage(botMessage.id) { it.copy(text = event.message, toolLabel = null) }
                    }
                }
            } catch (e: Exception) {    //리스트 중에서 봇 말풍선 하나의 글자를 에러 메시지로 바꿈
                android.util.Log.e("ChatDebug", "stream failed", e)
                updateMessage(botMessage.id) { it.copy(text = e.toErrorMessage(), toolLabel = null) }
            } finally {
                _sending.value = false
            }
        }
    }

    fun open(id: String) {
        if (_sending.value) return
        viewModelScope.launch {
            try {
                val history = chatRepository.getMessages(id)
                conversationId = id
                _messages.value = history.map { ChatMessage(id = nextId++, isMine = it.role == "USER", text = it.text) }    //nextId는 말풍선 식별용이라 대화를 다시 열어도 0으로 초기화하지 않고 이어서 쓰고, 대화 이력으로 현재 말풍선 목록을 통째로 교체함
            } catch (e: Exception) {
                _toast.emit(e.toErrorMessage())
            }
        }
    }

    fun newConversation() {
        if (_sending.value) return
        conversationId = null
        _messages.value = emptyList()
    }

    fun confirm(messageId: Long, action: PendingActionResponse) {
        viewModelScope.launch {
            try {
                chatRepository.confirm(action.id)
                updateMessage(messageId) { it.copy(pendingActions = it.pendingActions - action) }
                _messages.value = _messages.value + ChatMessage(id = nextId++, isMine = false, text = "${action.summary} 완료")   //ui에 삭제 완료 텍스트 띄움(ai의 응답으로 표시)
                _toast.emit("삭제했습니다.")
            } catch (e: Exception) {
                _toast.emit(e.toErrorMessage())
            }
        }
    }

    private fun updateMessage(id: Long, change: (ChatMessage) -> ChatMessage) { //ai의 응답 대화를 변경함
        _messages.value = _messages.value.map { if (it.id == id) change(it) else it }
    }
}
