package com.todo.todo_xml.chat

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(
    private val chatApi: ChatApi,
) {
    private val gson = Gson()

    /* Flux : 하나씩 도착하는 값의 흐름, ServerSentEvent : sse이벤트
    * event: start
    * data: {"conversationId":"550e..."}   -> sse 이벤트 하나마다 이름과 내용이 있음
    * event: tool
    * data: {"name":"listTodos","label":"할일 조회 중"}
    * event: delta
    * data: {"text":"내일은 "}    -> delta는 Flux로 Spring AI가 알아서 흘려즘
    * event: delta
    * data: {"text":"치과 10시가 있어요"}
    * event: done
    * data: {ChatReply 전체}
    */
    fun stream(request: ChatRequest): Flow<ChatEvent> = flow {  //Flow를 만들어서 바로 반환만 하고, 실제 요청·대기는 collect할 때 flow { } 안에서 하므로 suspend 안 씀
        chatApi.stream(request).use { body ->   //플로우로 값을 emit으로 반환하는중 끝나거나 문제 생기면 스트림을 닫는다
            val source = body.source()  //응답 본문을 읽을 수 있는 스트림
            var eventName = ""
            while (true) {
                val line = source.readUtf8Line() ?: break   //응답을 기다리며 본문을 줄단위로 읽음(Flux라서 stream으로 응답을 받음), 서버가 응답을 다 보내고나서 연결이 닫히면 readUtf8Line()이 null을 반환
                when {
                    line.startsWith("event:") -> eventName = line.removePrefix("event:").trim()
                    line.startsWith("data:") -> toEvent(eventName, line.removePrefix("data:"))?.let { emit(it) }    //값을
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun confirm(actionId: String): ConfirmResponse = chatApi.confirm(actionId)

    suspend fun getConversations(): List<ConversationResponse> = chatApi.getConversations()

    suspend fun getMessages(conversationId: String): List<ChatMessageResponse> = chatApi.getMessages(conversationId)

    suspend fun deleteConversation(conversationId: String) {
        chatApi.deleteConversation(conversationId)
    }

    private fun toEvent(eventName: String, data: String): ChatEvent? = when (eventName) {
        "start" -> gson.fromJson(data, ChatEvent.Start::class.java) //들어온 값을 ChatEvent.Start객체로 변환
        "tool" -> gson.fromJson(data, ChatEvent.Tool::class.java)
        "delta" -> gson.fromJson(data, ChatEvent.Delta::class.java)
        "done" -> ChatEvent.Done(gson.fromJson(data, ChatReply::class.java))    //ChatEvent.Done(들어온 값을 ChatReply객체로 변환)
        "error" -> gson.fromJson(data, ChatEvent.Error::class.java)
        else -> null
    }
}
