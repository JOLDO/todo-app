package com.todo.todo_xml.device

import com.google.android.gms.tasks.Tasks
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceRepository @Inject constructor(
    private val deviceApi: DeviceApi,
) {
    private suspend fun getFid(): String = withContext(Dispatchers.IO) {    //register·unregister에서 호출, IO 스레드에서 FID를 받아 돌려줌 (Tasks.await가 스레드를 막기 때문에 IO에서)
        //Tasks.await(task)는 Firebase가 task를 끝낼 때까지 현재 스레드를 멈추고 기다렸다가, 끝나면 다음 줄로 진행
        Tasks.await(FirebaseMessaging.getInstance().register()) //먼저 fcm에 이 기기를 fid로 등록
        Tasks.await(FirebaseInstallations.getInstance().id) //fid값을 받아옴 (마지막 줄 값이 getFid()의 반환값)
    }

    //FCM에 기기를 fid로 등록(getFid 안의 register())하고 그 fid를 서버에 보냄, 로그인할 때 사용 (onRegistered에서 쓰면 무한 반복)
    suspend fun register() {    //로그인 할때마다 fcm에 이 기기를 fid로 등록, 로그아웃 할때 제거
        register(getFid())
    }

    suspend fun register(fid: String) { //이미 fid를 알고 있을때 사용
        deviceApi.register(DeviceTokenRequest(fid))
    }

    suspend fun unregister() {
        val fid = withContext(Dispatchers.IO) { Tasks.await(FirebaseInstallations.getInstance().id) }   //기기등록없이 등록되어있던 fid값을 받아옴
        deviceApi.unregister(DeviceTokenRequest(fid))   //그걸 이용해 제거
    }
}
