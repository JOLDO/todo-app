package com.todo.todo_xml.network

import android.content.Context
import android.os.Build
import com.todo.todo_xml.auth.AuthApi
import com.todo.todo_xml.chat.ChatApi
import com.todo.todo_xml.device.DeviceApi
import com.todo.todo_xml.notification.NotificationApi
import com.todo.todo_xml.todo.TodoApi
import com.todo.todo_xml.user.UserApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

// 내가 생성자를 못 고치는 라이브러리 객체(OkHttp, Retrofit)나 인터페이스(AuthApi)를 만드는 법을 등록
// SingletonComponent: 앱이 살아 있는 동안 유지되는 컨테이너에 등록
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    // 에뮬레이터에서 본 내 PC의 localhost:8080
//    private const val BASE_URL = "http://10.0.2.2:8080/"
    private val BASE_URL =
        if (Build.HARDWARE == "ranchu") "http://10.0.2.2:8080/"
        else "http://172.30.1.78:8080/"

    @Provides
    @Singleton
    //EncryptedCookieJar 객체 만들어짐
    fun provideCookieJar(@ApplicationContext context: Context): CookieJar = EncryptedCookieJar(context) //쿠키를 암호화해서 기기(SharedPreferences)에 저장

    // 파라미터 tokenStore는 Hilt가 넣어줌 (TokenStore의 @Inject constructor로 만든 것)
    @Provides
    @Singleton
    fun provideOkHttp(tokenStore: TokenStore, cookieJar: CookieJar, tokenAuthenticator: TokenAuthenticator): OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .authenticator(tokenAuthenticator)
        // 모든 요청에 access token 붙이기 (로그인 전이면 안 붙임)
        // 요청 보내기 전에 토큰 확인: 없으면 원래 요청 그대로, 있으면 Authorization: Bearer 헤더 붙여서 보냄
        // 응답은 손대지 않고 그대로 반환 (proceed 이후 코드 없음)
        .addInterceptor { chain ->
            val token = tokenStore.accessToken
            val request = if (token == null) chain.request()
            else chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            chain.proceed(request)  //response = chain.proceed(request)이렇게 응답을 받아서 가로채서 고칠수 있음, 즉, chain.proceed(request)이전 코드에선 요청을 다룬다.

        }
        // Logcat에 요청/응답 전체 출력 (태그 okhttp.OkHttpClient, HttpLoggingInterceptor.Level.BODY는 헤더 + 바디)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttp: OkHttpClient): Retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())   // JSON ↔ data class
        .build()

    // Retrofit이 AuthApi 인터페이스의 구현체를 만들어 줌 → 화면에서 @Inject로 받아 씀
    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun provideTodoApi(retrofit: Retrofit): TodoApi = retrofit.create(TodoApi::class.java)

    @Provides
    @Singleton
    fun provideChatApi(retrofit: Retrofit): ChatApi = retrofit.create(ChatApi::class.java)

    @Provides
    @Singleton
    fun provideNotificationApi(retrofit: Retrofit): NotificationApi = retrofit.create(NotificationApi::class.java)

    @Provides
    @Singleton
    fun provideDeviceApi(retrofit: Retrofit): DeviceApi = retrofit.create(DeviceApi::class.java)

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi = retrofit.create(UserApi::class.java)
}
