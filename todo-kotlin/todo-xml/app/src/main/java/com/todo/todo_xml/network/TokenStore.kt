package com.todo.todo_xml.network

import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

// access token 보관 (메모리). 로그인 성공 시 저장, 로그아웃 시 null
// 앱을 완전히 끄면 사라짐 → 다시 로그인
// @Singleton: Hilt가 앱 전체에 하나만 만듦 / @Inject constructor: Hilt가 이 생성자로 직접 만들 수 있음 (모듈 등록 불필요)
@Singleton
class TokenStore @Inject constructor() {
    var accessToken: String? = null

    val expired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)  //버퍼에 쌓아놓고 빼갈 수 있는 수 (tryEmit은 기다리지 않아서 버퍼가 없으면 신호가 버려짐)
}
