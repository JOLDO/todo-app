package com.todo.notification.fcm;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Firebase 연결 (FCM 푸시 보내는 객체 FirebaseMessaging을 빈으로 등록)
 * - fcm.credentials-path(서비스 계정 키 JSON 파일 경로)가 비어 있지 않을 때만 켜짐
 *   → 키가 없는 개발 환경/테스트에서는 이 빈이 안 만들어지고 앱은 그대로 뜸
 * - 키 파일은 비밀이라 git에 넣지 말고 서버에만 두고 경로를 환경변수로 넘길 것
 *   (Firebase 콘솔 → 프로젝트 설정 → 서비스 계정 → 새 비공개 키 생성)
 *
 *
 *   1. 앱을 깔고 처음 켜면 Firebase SDK가 그 기기(앱 설치)용 FID를 만듦. 서버와는 상관없이 기기 안에서 생김.
 *   2. 앱이 로그인한 뒤 그 FID를 POST /api/devices로 서버에 보내고, device_token 테이블에 (userId, FID)로 저장함
 */
@Configuration
@ConditionalOnExpression("!'${fcm.credentials-path:}'.isBlank()")  // 키 경로가 비어 있으면 이 클래스 전체를 건너뜀 (FCM 꺼짐)
public class FcmConfig {

    @Bean
    public FirebaseMessaging firebaseMessaging(@Value("${fcm.credentials-path}") String credentialsPath) throws IOException {   // 설정의 키 파일 경로를 받음
        try (InputStream in = new FileInputStream(credentialsPath)) {   // 키 JSON 파일 열기 (try가 끝나면 자동으로 닫힘)
            FirebaseOptions options = FirebaseOptions.builder()         // Firebase 연결 설정 조립
                    .setCredentials(GoogleCredentials.fromStream(in))   //키 파일(in)의 JSON을 읽어서 인증 정보 객체를 만들어서 연결설정에 넣음. 안에 project_id, client_email, private_key
                    .build();
            FirebaseApp app = FirebaseApp.getApps().isEmpty()   // 만들어진 Firebase 연결이 하나도 없으면
                    ? FirebaseApp.initializeApp(options)    // → 방금 만든 설정(인증 정보)으로 새로 만들고
                    : FirebaseApp.getInstance();    // → 이미 있으면 그걸 꺼내 씀
            return FirebaseMessaging.getInstance(app);  //이 Firebase 연결로 푸시 보내는 도구를 하나 꺼냄
        }
    }
}
