package com.todo.todo_xml.auth

import retrofit2.http.Body
import retrofit2.http.POST

// 서버 AuthController와 같은 모양
interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): TokenResponse

    @POST("api/auth/signup")
    suspend fun signup(@Body request: SignupRequest): UserResponse

    @POST("api/auth/logout")
    suspend fun logout()

    @POST("api/auth/refresh")
    suspend fun refresh(): TokenResponse
}

// 요청: {"email": "...", "password": "..."}
data class LoginRequest(val email: String, val password: String)

// 응답: {"accessToken": "eyJ...", "tokenType": "Bearer", "expiresIn": 1800}
// refresh token은 body가 아니라 쿠키로 옴 → EncryptedCookieJar가 저장
data class TokenResponse(val accessToken: String, val tokenType: String, val expiresIn: Long)

data class SignupRequest(val email: String, val password: String, val nickname: String)

data class UserResponse(val id: Long, val email: String, val nickname: String, val createdAt: String)
