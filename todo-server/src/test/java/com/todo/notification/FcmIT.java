package com.todo.notification;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.todo.notification.dto.NotificationCreatedEvent;
import com.todo.notification.dto.NotificationResponse;
import com.todo.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * FCM: 기기 등록/삭제 API, 알람 → 기기마다 전송, 없는 기기(UNREGISTERED) 정리, 비밀번호 변경 시 정리
 * 진짜 구글 서버로는 안 보냄: FirebaseMessaging을 가짜(mock) 빈으로 넣어서 send()가 불렸는지만 확인
 */
@IntegrationTest
class FcmIT {

    private static final String PASSWORD = "password123";

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    ApplicationEventPublisher eventPublisher;
    @Autowired
    TransactionTemplate transactionTemplate;

    // 키가 없어서 FcmConfig는 꺼져 있음 → 가짜 빈을 넣어 FCM이 켜진 상태처럼 만듦
    @MockitoBean
    FirebaseMessaging firebaseMessaging;

    @Test
    @DisplayName("등록: 같은 FID를 다시 보내도 한 줄, 다른 계정이 같은 기기로 등록하면 주인만 바뀜")
    void registerIsIdempotentAndReassigns() throws Exception {
        User a = signupAndLogin();
        User b = signupAndLogin();
        String fid = newFid();

        register(a, fid);
        register(a, fid);
        assertThat(ownerOf(fid)).isEqualTo(a.id());
        assertThat(count(fid)).isEqualTo(1);

        register(b, fid);
        assertThat(ownerOf(fid)).isEqualTo(b.id());
        assertThat(count(fid)).isEqualTo(1);
    }

    @Test
    @DisplayName("삭제: 남의 FID는 안 지워지고(204, 아무 일 없음) 내 것만 지워짐")
    void unregisterOnlyOwn() throws Exception {
        User a = signupAndLogin();
        User b = signupAndLogin();
        String fid = newFid();
        register(a, fid);

        unregister(b, fid);
        assertThat(count(fid)).isEqualTo(1);

        unregister(a, fid);
        assertThat(count(fid)).isZero();
    }

    @Test
    @DisplayName("알람 커밋 후: 그 사용자의 기기 수만큼 FCM 전송 (비동기)")
    void sendsToEveryDevice() throws Exception {
        User a = signupAndLogin();
        register(a, newFid());
        register(a, newFid());

        publishReminder(a.id());

        verify(firebaseMessaging, timeout(5000).times(2)).send(any(Message.class));
    }

    @Test
    @DisplayName("FCM이 UNREGISTERED(없는 기기)라고 하면 그 FID를 지움")
    void unregisteredDeviceIsDeleted() throws Exception {
        User a = signupAndLogin();
        String fid = newFid();
        register(a, fid);
        FirebaseMessagingException unregistered = mock(FirebaseMessagingException.class);
        when(unregistered.getMessagingErrorCode()).thenReturn(MessagingErrorCode.UNREGISTERED);
        when(firebaseMessaging.send(any(Message.class))).thenThrow(unregistered);

        publishReminder(a.id());

        waitUntilZero(fid);
        assertThat(count(fid)).isZero();
    }

    @Test
    @DisplayName("비밀번호 변경 = 모든 기기 로그아웃 → 그 사용자의 FID 전부 삭제")
    void passwordChangeDeletesAllDevices() throws Exception {
        User a = signupAndLogin();
        register(a, newFid());
        register(a, newFid());

        mvc.perform(patch("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, a.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"newpassword123\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbcTemplate.queryForObject("select count(*) from device_token where user_id = ?", Integer.class, a.id()))
                .isZero();
    }

    // ---- 도우미

    record User(Long id, String bearer) {
    }

    private User signupAndLogin() throws Exception {
        String email = "fcm-" + UUID.randomUUID() + "@test.com";
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"tester\"}"))
                .andExpect(status().isCreated());
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String bearer = "Bearer " + json.readTree(login).get("accessToken").asString();
        String me = mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andReturn().getResponse().getContentAsString();
        return new User(json.readTree(me).get("id").asLong(), bearer);
    }

    private void register(User user, String fid) throws Exception {
        mvc.perform(post("/api/devices").header(HttpHeaders.AUTHORIZATION, user.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + fid + "\"}"))
                .andExpect(status().isNoContent());
    }

    private void unregister(User user, String fid) throws Exception {
        mvc.perform(delete("/api/devices").header(HttpHeaders.AUTHORIZATION, user.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + fid + "\"}"))
                .andExpect(status().isNoContent());
    }

    // ReminderService처럼 트랜잭션 안에서 이벤트 발행 → 커밋 후 FCM 리스너 실행
    private void publishReminder(Long userId) {
        NotificationResponse notification = new NotificationResponse(1L, 1L, "치과", "30분 후 시작",
                LocalDateTime.now(), false, LocalDateTime.now());
        transactionTemplate.executeWithoutResult(status ->
                eventPublisher.publishEvent(new NotificationCreatedEvent(userId, notification)));
    }

    private static String newFid() {
        return "fid-" + UUID.randomUUID();
    }

    private Long ownerOf(String fid) {
        return jdbcTemplate.queryForObject("select user_id from device_token where token = ?", Long.class, fid);
    }

    private int count(String fid) {
        return jdbcTemplate.queryForObject("select count(*) from device_token where token = ?", Integer.class, fid);
    }

    // FCM 리스너가 비동기라 삭제될 때까지 잠깐 기다림 (최대 5초)
    private void waitUntilZero(String fid) throws InterruptedException {
        for (int i = 0; i < 50 && count(fid) > 0; i++) {
            Thread.sleep(100);
        }
    }
}
