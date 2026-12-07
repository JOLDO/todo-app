package com.todo.todo_xml.user

import com.todo.todo_xml.network.TokenStore
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepository @Inject constructor(
    private val userApi: UserApi,
    private val tokenStore: TokenStore,
) {
    suspend fun getMe(): UserResponse = userApi.getMe()

    suspend fun updateProfile(nickname: String): UserResponse =
        userApi.updateProfile(UpdateProfileRequest(nickname))

    //반환타입이 Unit이면 Retrofit이 실패(4xx·5xx) 때 HttpException을 알아서 던짐
    suspend fun changePassword(currentPassword: String, newPassword: String) {
        userApi.changePassword(ChangePasswordRequest(currentPassword, newPassword))
        tokenStore.accessToken = null
    }

    suspend fun withdraw(password: String) {
        userApi.withdraw(WithdrawRequest(password))
        tokenStore.accessToken = null
    }
}
