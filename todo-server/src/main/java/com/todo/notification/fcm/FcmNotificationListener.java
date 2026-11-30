package com.todo.notification.fcm;

import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import com.todo.notification.dto.NotificationCreatedEvent;
import com.todo.notification.dto.NotificationResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * 알람이 DB에 저장되고 커밋되면(ReminderService → NotificationCreatedEvent) 그 사용자의 모든 기기로 FCM 푸시
 * - 커밋 후(@TransactionalEventListener): 롤백된 알람이 기기로 가는 일 방지 (SSE 때와 같은 이유)
 * - 다른 스레드(@Async): 구글 서버 호출이 느려도 알람 스케줄러가 다음 알람 처리를 기다리지 않게
 * - FCM이 꺼져 있으면(키 없음 → FirebaseMessaging 빈 없음) 아무것도 안 함
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FcmNotificationListener {

    // 빈이 없을 수도 있어서(FcmConfig가 꺼진 경우, 키가 없는 경우) 바로 주입받지 않고 "있으면 꺼내 쓰는" 방식
    // private final FirebaseMessaging firebaseMessaging;   // 이렇게 받으면 컨피그안의 빈이 없을수도 있어서 에러가 남
    private final ObjectProvider<FirebaseMessaging> firebaseMessaging;
    private final DeviceTokenRepository deviceTokenRepository;

    @Async  //알람스케쥴러가 10초마다 할일을 체크해서 알람을 등록해주는데 그때 외부서버에서 오는 fcm의 응답을 알람스케쥴러가 밀리면서 까지 기다릴 필요 없이 비동기로 진행
    @TransactionalEventListener //외부에 transaction이 있어야 transaction이 끝난 후 commit이 되어야 이벤트가 발동함
    public void onCreated(NotificationCreatedEvent event) {
        FirebaseMessaging messaging = firebaseMessaging.getIfAvailable();
        if (messaging == null) {
            return;   // FCM 꺼짐 (개발/테스트 환경)
        }
        List<DeviceToken> devices = deviceTokenRepository.findAllByUserId(event.userId());
        for (DeviceToken device : devices) {    //해당 유저로 로그인하여 토큰이 등록이 된 기기 마다 반복
            try {
                messaging.send(toMessage(device.getToken(), event.notification())); //메시지를 보냄
            } catch (FirebaseMessagingException e) {
                // UNREGISTERED: 앱이 지워졌거나 FID가 바뀐 기기 → 앞으로도 계속 실패하니 토큰 삭제
                if (e.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                    deviceTokenRepository.deleteByToken(device.getToken());
                    log.info("FCM 없는 기기 → 토큰 삭제: userId={}", event.userId());
                    continue;
                }
                // 그 외(구글 서버 일시 장애 등): 한 기기가 실패해도 나머지 기기에는 계속 보냄. 알람은 DB에 있어서 앱의 알람 목록에서는 보임
                log.warn("FCM 전송 실패: userId={} notificationId={} code={}",
                        event.userId(), event.notification().id(), e.getMessagingErrorCode(), e);
            }
        }
    }

    /**
     * 기기 하나에 보낼 메시지
     * - setFid: 받을 기기(Firebase Installation ID). 예전 방식인 setToken(등록 토큰)은 deprecated라 FID로 보냄
     * - notification: 앱이 꺼져 있어도 안드로이드가 알림창에 바로 띄우는 제목/내용
     * - data: 앱이 알림을 눌렀을 때 어느 알람/할일 화면을 열지 알 수 있게 id를 같이 보냄 (값은 문자열만 가능)
     * - priority HIGH: 절전(Doze) 상태에서도 바로 전달 (알람은 시간이 중요해서)
     */
    static Message toMessage(String token, NotificationResponse notification) { //메시지 형태를 만들어줌
        return Message.builder()
                .setFid(token)
                .setNotification(Notification.builder()
                        .setTitle(notification.title())
                        .setBody(notification.message())
                        .build())
                .putData("notificationId", String.valueOf(notification.id()))
                .putData("todoId", String.valueOf(notification.todoId()))
                .setAndroidConfig(AndroidConfig.builder()
                        .setPriority(AndroidConfig.Priority.HIGH)   //안드로이드 설정: 전달 우선순위 높음
                        .build())
                .build();
    }
}
