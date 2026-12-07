package com.todo.todo_xml.todo

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface TodoApi {
    @GET("api/todos")
    suspend fun getTodos(): List<TodoResponse>

    @GET("api/todos/{id}")
    suspend fun getTodo(@Path("id") id: Long): TodoResponse

    @POST("api/todos")
    suspend fun create(@Body request: TodoRequest): TodoResponse    //@Body는 요청 body에 json으로 TodoRequest형태로 보내라

    @PUT("api/todos/{id}")
    suspend fun update(@Path("id") id: Long, @Body request: TodoRequest): TodoResponse

    @DELETE("api/todos/{id}")
    suspend fun delete(@Path("id") id: Long)

    @PATCH("api/todos/{id}/complete")
    suspend fun complete(@Path("id") id: Long): TodoResponse

    @PATCH("api/todos/{id}/incomplete")
    suspend fun incomplete(@Path("id") id: Long): TodoResponse

    @GET("api/todos/stats")
    suspend fun getStats(): TodoStatsResponse
}

data class TodoStatsResponse(
    val total: Long,
    val completed: Long,
    val completionRate: Double,
    val byPriority: List<PriorityCount>,
)

data class PriorityCount(
    val priority: Int,
    val total: Long,
    val completed: Long,
)

data class TodoRequest(
    val title: String,
    val content: String?,
    val startAt: String,
    val endAt: String,
    val priority: Int,
    val remindMinutesBefore: Int?,
)

data class TodoResponse(
    val id: Long,
    val title: String,
    val content: String?,
    val startAt: String,
    val endAt: String,
    val priority: Int,
    val remindMinutesBefore: Int?,
    val remindAt: String?,
    val completed: Boolean,
    val source: String,
    val createdAt: String,
    val updatedAt: String,
)
