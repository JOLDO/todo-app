package com.todo.todo_xml.user

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH

interface UserApi {
    @GET("api/users/me")
    suspend fun getMe(): UserResponse

    @PATCH("api/users/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): UserResponse

    @PATCH("api/users/me/password")
    suspend fun changePassword(@Body request: ChangePasswordRequest)

    @HTTP(method = "DELETE", path = "api/users/me", hasBody = true)
    suspend fun withdraw(@Body request: WithdrawRequest)
}

data class UserResponse(
    val id: Long,
    val email: String,
    val nickname: String,
    val createdAt: String,
)

data class UpdateProfileRequest(val nickname: String)

data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

data class WithdrawRequest(val password: String)
