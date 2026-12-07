package com.todo.todo_xml.todo

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TodoRepository @Inject constructor(
    private val todoApi: TodoApi,
) {
    suspend fun getTodos(): List<TodoResponse> = todoApi.getTodos()

    suspend fun getTodo(id: Long): TodoResponse = todoApi.getTodo(id)

    suspend fun create(request: TodoRequest): TodoResponse = todoApi.create(request)

    suspend fun update(id: Long, request: TodoRequest): TodoResponse = todoApi.update(id, request)

    suspend fun delete(id: Long) {
        todoApi.delete(id)
    }

    suspend fun complete(id: Long): TodoResponse = todoApi.complete(id)

    suspend fun incomplete(id: Long): TodoResponse = todoApi.incomplete(id)

    suspend fun getStats(): TodoStatsResponse = todoApi.getStats()
}
