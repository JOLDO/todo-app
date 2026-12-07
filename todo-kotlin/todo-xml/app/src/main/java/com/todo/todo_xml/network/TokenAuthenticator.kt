package com.todo.todo_xml.network

import com.google.gson.Gson
import com.todo.todo_xml.auth.TokenResponse
import okhttp3.Authenticator
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: TokenStore,
    cookieJar: CookieJar,
) : Authenticator {

    private val refreshClient = OkHttpClient.Builder().cookieJar(cookieJar).build() //토큰 갱신용(쿠키에 들어있는 갱신토큰을 담아줌)

    override fun authenticate(route: Route?, response: Response): Request? {    //서버가 401을 보내면 okhttp가 부르는 함수   //request형태로 반환되면 요청을 알아서 보냄
        //401이 나온 응답과 그 응답의 원인인 요청을 response가 가지고 있음
        //401응답, 그 응답의 원인인 요청의 주소(encodedPath: http://10.0.2.2:8080/api/todos?size=100이면 포트 이후의 주소)
        if (response.request.url.encodedPath.startsWith("/api/auth/")) return null
        if (response.priorResponse != null) return null //새 토큰으로 다시 보냈는데도 또 401이 왔으면

        synchronized(this) {    //한번에 하나의 스레드만 접근가능
            val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")   //요청 보냈던 access토큰
            val currentToken = tokenStore.accessToken   //메모리의 토큰
            if (currentToken != null && currentToken != sentToken) {    //메모리에 토큰 있고, 그 토큰과 요청 보낸 토큰이 다르다면
                return withToken(response.request, currentToken)    //메모리에 있는 토큰을 헤더에 실어서 요청
            }

            val newToken = refresh(response.request.url)    //갱신
            if (newToken == null) {
                tokenStore.accessToken = null   //토큰을 없앰
                tokenStore.expired.tryEmit(Unit)    //갱신 실패 신호
                return null
            }
            tokenStore.accessToken = newToken
            return withToken(response.request, newToken)    //새로 갱신안 토큰으로 요청
        }
    }

    private fun refresh(url: HttpUrl): String? {
        val request = Request.Builder()
            .url(url.newBuilder().encodedPath("/api/auth/refresh").query(null).build()) //query(null)은 쿼리 파람을 붙이지 않음
            .post(ByteArray(0).toRequestBody()) //빈 바디, post로
            .build()
        return try {
            refreshClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null //응답받은게 200이 아닐때
                Gson().fromJson(response.body.string(), TokenResponse::class.java).accessToken  //액세스토큰을 반환
            }
        } catch (e: IOException) {
            null
        }
    }

    private fun withToken(request: Request, token: String): Request =
        request.newBuilder().header("Authorization", "Bearer $token").build()   //요청에 메모리의 토큰을 넣음
}
