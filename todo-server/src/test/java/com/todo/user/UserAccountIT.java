package com.todo.user;

import com.todo.ai.action.PendingAction;
import com.todo.ai.action.PendingActionRepository;
import com.todo.ai.action.PendingActionType;
import com.todo.ai.conversation.ChatConversation;
import com.todo.ai.conversation.ChatConversationRepository;
import com.todo.ai.guard.ChatUsageLog;
import com.todo.ai.guard.ChatUsageLogRepository;
import com.todo.ai.guard.ToolCallLog;
import com.todo.ai.guard.ToolCallLogRepository;
import com.todo.notification.Notification;
import com.todo.notification.NotificationRepository;
import com.todo.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SuppressWarnings("removal")   // ChatMemory (Spring AI 2.1 deprecated)
@IntegrationTest
class UserAccountIT {

    private static final String PASSWORD = "password123";

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    StringRedisTemplate redis;
    @Autowired
    NotificationRepository notificationRepository;
    @Autowired
    ChatConversationRepository conversationRepository;
    @Autowired
    ChatMemory chatMemory;
    @Autowired
    PendingActionRepository pendingActionRepository;
    @Autowired
    ToolCallLogRepository toolCallLogRepository;
    @Autowired
    ChatUsageLogRepository usageLogRepository;

    record Account(long userId, String email, MockHttpServletResponse login) {
        String bearer(JsonMapper json) throws Exception {
            return "Bearer " + json.readTree(login.getContentAsString()).get("accessToken").asString();
        }

        String refresh() {
            String header = login.getHeader(HttpHeaders.SET_COOKIE);
            return header.substring("refreshToken=".length(), header.indexOf(';'));
        }
    }

    @Test
    @DisplayName("닉네임 수정 + 검증")
    void updateNickname() throws Exception {
        Account a = signupAndLogin();
        mvc.perform(patch("/api/users/me").header(HttpHeaders.AUTHORIZATION, a.bearer(json))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\"  새닉네임 \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("새닉네임"));
        mvc.perform(patch("/api/users/me").header(HttpHeaders.AUTHORIZATION, a.bearer(json))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nickname\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("비밀번호 변경 → 모든 기기 로그아웃 (access 즉시 401, refresh 401), 새 비밀번호로만 로그인")
    void changePasswordLogsOutEverywhere() throws Exception {
        Account deviceA = signupAndLogin();
        MockHttpServletResponse deviceB = login(deviceA.email(), PASSWORD);
        Account b = new Account(deviceA.userId(), deviceA.email(), deviceB);

        // 틀린 현재 비밀번호 / 같은 비밀번호
        changePassword(deviceA, "wrong-pass", "newPassword456").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USER_003"));
        changePassword(deviceA, PASSWORD, PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("USER_004"));

        MockHttpServletResponse changed = changePassword(deviceA, PASSWORD, "newPassword456")
                .andExpect(status().isNoContent()).andReturn().getResponse();
        assertThat(changed.getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");

        for (Account device : new Account[]{deviceA, b}) {
            mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, device.bearer(json)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_004"));
            assertThat(refresh(device.refresh()).getStatus()).isEqualTo(401);
        }

        Thread.sleep(1100);   // 같은 초에 발급된 토큰도 무효로 보므로 (TokenBlacklist.revokeAllForUser)
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(deviceA.email(), PASSWORD)))
                .andExpect(status().isUnauthorized());
        MockHttpServletResponse relogin = login(deviceA.email(), "newPassword456");
        mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION,
                        new Account(deviceA.userId(), deviceA.email(), relogin).bearer(json)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("탈퇴: 저장소 전부(할일, 벡터, 알람, 대화, 대화 기억, 확인 대기, 로그, 토큰, Redis)에서 이 사용자 데이터가 사라짐")
    void withdrawDeletesEverything() throws Exception {
        Account a = signupAndLogin();
        Account other = signupAndLogin();   // 다른 사용자 데이터는 남아야 함
        long userId = a.userId();

        createTodo(a);
        createTodo(other);
        waitForVectors(userId);
        LocalDateTime now = LocalDateTime.now();
        notificationRepository.save(Notification.reminder(userId, 1L, "t", "m", now, now));
        ChatConversation conversation = conversationRepository.save(ChatConversation.start(userId, "안녕", now));
        chatMemory.add(conversation.getId(), new UserMessage("안녕"));
        pendingActionRepository.save(PendingAction.create(userId, conversation.getId(), PendingActionType.DELETE_TODO, 1L, "s", now));
        toolCallLogRepository.save(ToolCallLog.of(userId, conversation.getId(), "listTodos", "todo_db", "{}", "[]", true, false, 1));
        usageLogRepository.save(ChatUsageLog.of(userId, conversation.getId(), 1, 1, 0L, 0, 1, true));
        String chatKey = "chat:daily:" + userId + ":" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        redis.opsForValue().set(chatKey, "3");

        // 비밀번호가 틀리면 아무것도 지우지 않음
        withdraw(a, "wrong-pass").andExpect(status().isBadRequest());
        assertThat(count("select count(*) from todo where user_id = ?", userId)).isEqualTo(1);

        withdraw(a, PASSWORD).andExpect(status().isNoContent());

        assertThat(count("select count(*) from users where id = ?", userId)).isZero();
        assertThat(count("select count(*) from todo where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from todo_vector_store where json_value(metadata, '$.userId') = ?", userId)).isZero();
        assertThat(count("select count(*) from notification where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from chat_conversation where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from SPRING_AI_CHAT_MEMORY where conversation_id = ?", conversation.getId())).isZero();
        assertThat(count("select count(*) from pending_action where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from tool_call_log where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from chat_usage_log where user_id = ?", userId)).isZero();
        assertThat(count("select count(*) from refresh_token where user_id = ?", userId)).isZero();
        assertThat(redis.hasKey(chatKey)).isFalse();

        // 토큰 / 로그인 모두 막힘
        mvc.perform(get("/api/todos").header(HttpHeaders.AUTHORIZATION, a.bearer(json)))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTH_004"));
        assertThat(refresh(a.refresh()).getStatus()).isEqualTo(401);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials(a.email(), PASSWORD)))
                .andExpect(status().isUnauthorized());

        // 다른 사용자는 그대로
        assertThat(count("select count(*) from todo where user_id = ?", other.userId())).isEqualTo(1);
        mvc.perform(get("/api/todos").header(HttpHeaders.AUTHORIZATION, other.bearer(json))).andExpect(status().isOk());
    }

    // ---- helpers

    private Account signupAndLogin() throws Exception {
        String email = "acct-" + UUID.randomUUID() + "@test.com";
        String signup = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"n\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Account(json.readTree(signup).get("id").asLong(), email, login(email, PASSWORD));
    }

    private MockHttpServletResponse login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse();
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private org.springframework.test.web.servlet.ResultActions changePassword(Account a, String current, String next) throws Exception {
        return mvc.perform(patch("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, a.bearer(json))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"currentPassword\":\"" + current + "\",\"newPassword\":\"" + next + "\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions withdraw(Account a, String password) throws Exception {
        return mvc.perform(delete("/api/users/me").header(HttpHeaders.AUTHORIZATION, a.bearer(json))
                .contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"" + password + "\"}"));
    }

    private MockHttpServletResponse refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/refresh").cookie(new Cookie("refreshToken", refreshToken))).andReturn().getResponse();
    }

    private void createTodo(Account a) throws Exception {
        mvc.perform(post("/api/todos").header(HttpHeaders.AUTHORIZATION, a.bearer(json)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"치과\",\"content\":\"스케일링\",\"startAt\":\"2026-12-01T10:00:00\",\"endAt\":\"2026-12-01T11:00:00\",\"priority\":3}"))
                .andExpect(status().isCreated());
    }

    // 임베딩은 커밋 후 비동기라 잠깐 기다림
    private void waitForVectors(long userId) throws InterruptedException {
        for (int i = 0; i < 50 && count("select count(*) from todo_vector_store where json_value(metadata, '$.userId') = ?", userId) == 0; i++) {
            Thread.sleep(100);
        }
        assertThat(count("select count(*) from todo_vector_store where json_value(metadata, '$.userId') = ?", userId)).isEqualTo(1);
    }

    private int count(String sql, Object arg) {
        Integer n = jdbc.queryForObject(sql, Integer.class, arg);
        return n == null ? 0 : n;
    }
}
