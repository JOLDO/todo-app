package com.todo.todo_xml.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl

// 서버가 준 쿠키(refreshToken)를 기억했다가 다음 요청에 자동으로 붙임 (메모리)
// 쿠키 Path=/api/auth라서 /api/auth/** 요청에만 붙음 (cookie.matches가 검사)
class MemoryCookieJar : CookieJar { //CookieJar는 헤더로 오가는 쿠키를 읽어서 응답에서는 쿠키를 저장하고 요청에 붙임
    private val cookies = mutableListOf<Cookie>()

    // 응답에 Set-Cookie가 있을 때: 같은 이름은 새 값으로 교체(이름은 같아도 만료시간이 다를수도 있어서 그냥 매번 이름만으로 확인해서 응답에 실린 쿠키를 넣는다.)
    @Synchronized   //여러 스레드에서도 하나의 스레드만 접근 가능하게
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            this.cookies.removeAll { it.name == cookie.name }
            this.cookies.add(cookie)
        }
    }

    // 요청 보내기 전: 이 주소에 맞고 안 만료된 쿠키만
    @Synchronized
    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        cookies.removeAll { it.expiresAt < now }    //만료시간이 지났으면 지우고
        return cookies.filter { it.matches(url) }   //쿠키의 domain·path·secure가 요청 url에 맞는 것만 실어줌 (path는 앞부분 일치)
    }
}
