package com.todo.todo_xml.device

import retrofit2.http.Body
import retrofit2.http.HTTP
import retrofit2.http.POST

interface DeviceApi {
    @POST("api/devices")
    suspend fun register(@Body request: DeviceTokenRequest)

    @HTTP(method = "DELETE", path = "api/devices", hasBody = true)  //retrofit은 @DELETE가 본문을 보내지 못해서 바디를 가지도록 세팅
    suspend fun unregister(@Body request: DeviceTokenRequest)
}

data class DeviceTokenRequest(
    val token: String,
)
