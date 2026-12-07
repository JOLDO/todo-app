package com.todo.todo_xml

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp

// 앱이 켜질 때 제일 먼저 만들어지는 객체. 여기서 Hilt 컨테이너(스프링의 ApplicationContext 같은 것)가 생김
// 매니페스트 <application android:name=".TodoApplication">로 등록
@HiltAndroidApp
class TodoApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        //채널 정보 생성
        val channel = NotificationChannel(REMINDER_CHANNEL_ID, "할일 알림", NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)    //안드로이드 알림 관리자에 채널 등록
    }

    companion object {
        /*
        //manifest에서 설정한 값과 같은 이름으로 알림 채널id를 만들어야 함(앱이 꺼져있을때 정해둔 채널로 알림을 띄우기 위해)
        <meta-data
            android:name="com.google.firebase.messaging.default_notification_channel_id"
            android:value="reminder" />
         */
        const val REMINDER_CHANNEL_ID = "reminder"
    }
}
