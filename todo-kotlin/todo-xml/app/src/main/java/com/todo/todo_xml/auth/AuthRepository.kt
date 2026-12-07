package com.todo.todo_xml.auth

import com.todo.todo_xml.network.TokenStore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val tokenStore: TokenStore,
) {
    suspend fun login(email: String, password: String) {
        val response = authApi.login(LoginRequest(email, password))
        tokenStore.accessToken = response.accessToken
    }

    suspend fun refresh() {
        val response = authApi.refresh()
        tokenStore.accessToken = response.accessToken
    }

    suspend fun signup(email: String, password: String, nickname: String) {
        authApi.signup(SignupRequest(email, password, nickname))
    }

    suspend fun logout() {
        try {
            authApi.logout()
        } finally {
            tokenStore.accessToken = null
        }
    }
}
