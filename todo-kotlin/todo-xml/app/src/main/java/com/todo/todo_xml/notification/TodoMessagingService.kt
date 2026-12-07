package com.todo.todo_xml.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.todo.todo_xml.MainActivity
import com.todo.todo_xml.R
import com.todo.todo_xml.TodoApplication
import com.todo.todo_xml.device.DeviceRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TodoMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationRepository: NotificationRepository

    @Inject
    lateinit var deviceRepository: DeviceRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)    //서비스에는 lifecycle에맞는 스코프가 없기때문에 직접 만듦 (onDestroy에서 cancel), Dispatchers.IO: 네트워크 요청이라 IO 스레드에서 실행
    //SupervisorJob() : 이 scope로 여러개 launch했을때 하나가 실패 해도 다른 것들은 계속 작동하도록 하기 위해, Job()을 쓰면 하나가 실패할 때 scope 전체가 취소되어 이후 launch도 실행 안 됨

    //앱이 켜져있을때 FCM 메시지가 오면 onMessageReceived가 실행되고, 꺼져있을땐 firebase에서 직접 알림을 띄움
    override fun onMessageReceived(message: RemoteMessage) {
        //서버의 FcmNotificationListener.toMessage로 메시지형태를 만들어지고 받아옴
        showNotification(message)   //알림을 띄움
        scope.launch {
            try {
                notificationRepository.refreshUnreadCount() //서버에서 안 읽은 알림 개수를 다시 받아옴 → 배지 갱신
                notificationRepository.notifyNewNotification()  //알림이 새로 생겼다고 신호 보냄 → 알림 화면이 목록 다시 불러옴
            } catch (e: Exception) {
            }
        }
    }

    //FCM 등록이 끝났을 때 호출 (로그인할 때마다, Firebase가 FID를 새로 발급했을 때)
    override fun onRegistered(installationId: String) {
        scope.launch {
            try {
                deviceRepository.register(installationId)
            } catch (e: Exception) {
            }
        }
    }

    private fun showNotification(message: RemoteMessage) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return    //권한이 있는지 확인
        //권한 있어야 진행
        val id = message.data["notificationId"]?.toIntOrNull() ?: 0 //서버가 보낸 알림 id
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP   //싱글 탑이기 때문에 mainactivity가 이미 떠 있으면 하나 더 만들지 않고, onNewIntent로 intent만 주입됨
            putExtra(MainActivity.EXTRA_TODO_ID, message.data["todoId"])    //todoId(키), message.data["todoId"](값)
            putExtra(MainActivity.EXTRA_NOTIFICATION_ID, message.data["notificationId"])
        }
        val pendingIntent = PendingIntent.getActivity(this, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)  //누를 때 실행할 intent를 맡겨 둠, id는 알림마다 다르게(같으면 todoId가 덮어써짐), IMMUTABLE: 다른 앱이 내용 못 바꿈

        val notification = NotificationCompat.Builder(this, TodoApplication.REMINDER_CHANNEL_ID)    //"reminder" 채널에 넣을 알림
            .setSmallIcon(R.drawable.ic_notifications)  //표시줄에 표시될 작은 아이콘
            .setContentTitle(message.notification?.title)   //제목
            .setContentText(message.notification?.body) //내용
            .setAutoCancel(true)    //떠있는 알람을 누르면 알림창에서 사라짐
            .setContentIntent(pendingIntent)    //알림을 누르면 pendingIntent로 MainActivity를 부름 (todoId를 넘겨 상세로 이동)
            .build()
        NotificationManagerCompat.from(this).notify(id, notification)   //알림창을 띄움
    }

    override fun onDestroy() {
        scope.cancel()  //꺼줘야함(안끄면 메모리 누수 위험)
        super.onDestroy()
    }
}
