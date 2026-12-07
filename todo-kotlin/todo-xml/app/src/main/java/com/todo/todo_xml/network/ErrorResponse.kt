package com.todo.todo_xml.network

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

data class ErrorResponse(
    val code: String,
    val message: String,
    val fieldErrors: Map<String, String>?,
    val remainingAttempts: Long?,
)

fun Throwable.toErrorMessage(): String = when (this) {
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        val error = runCatching { Gson().fromJson(body, ErrorResponse::class.java) }.getOrNull()    //성공하면 ErrorResponse형태로, 실패하면 null
        when {
            error == null -> "서버 오류가 발생했습니다. (${this.code()})"
            !error.fieldErrors.isNullOrEmpty() -> error.fieldErrors.values.joinToString("\n")
            error.remainingAttempts != null -> "${error.message}\n남은 시도: ${error.remainingAttempts}회"
            else -> error.message
        }
    }
    is IOException -> "서버에 연결할 수 없습니다."
    else -> message ?: "오류가 발생했습니다."
}
