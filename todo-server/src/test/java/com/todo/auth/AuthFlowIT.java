package com.todo.auth;

import com.todo.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 실제 MariaDB/Redis 위에서 인증 전체 흐름: 가입 → 로그인 → refresh 교체 → 재사용 감지 → 로그아웃 블랙리스트
@IntegrationTest
class AuthFlowIT {

    private static final String PASSWORD = "password123";

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;
    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("로그인: access는 body, refresh는 HttpOnly/SameSite=Strict/Path=/api/auth 쿠키")
    void loginIssuesTokens() throws Exception {
        String email = signup();
        MockHttpServletResponse login = login(email);

        String setCookie = login.getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("refreshToken=", "HttpOnly", "SameSite=Strict", "Path=/api/auth");
        assertThat(login.getContentAsString()).doesNotContain(refreshValue(login));   // body에는 refresh 없음

        mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, bearer(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
    }

    @Test
    @DisplayName("refresh 교체 → 유예 시간 내 재요청은 허용(쿠키 없음) → 유예 이후 옛 토큰 재사용은 그 기기(family) 전체 종료")
    void rotationGraceAndReuseDetection() throws Exception {
        String email = signup();
        MockHttpServletResponse deviceA = login(email);
        MockHttpServletResponse deviceB = login(email);
        String oldA = refreshValue(deviceA);

        MockHttpServletResponse rotated = refresh(oldA);
        assertThat(rotated.getStatus()).isEqualTo(200);
        String newA = refreshValue(rotated);
        assertThat(newA).isNotEqualTo(oldA);

        // 여러 탭이 동시에 refresh한 상황: 방금 교체된 토큰 → access만 새로, 쿠키는 안 줌
        MockHttpServletResponse concurrent = refresh(oldA);
        assertThat(concurrent.getStatus()).isEqualTo(200);
        assertThat(concurrent.getHeader(HttpHeaders.SET_COOKIE)).isNull();

        // 교체된 지 1분 지난 것으로 만들고 옛 토큰을 다시 쓰면 → 탈취로 판단
        jdbcTemplate.update("update refresh_token set revoked_at = date_sub(revoked_at, interval 1 minute) where revoked_at is not null");
        MockHttpServletResponse reused = refresh(oldA);
        assertThat(reused.getStatus()).isEqualTo(401);
        assertThat(reused.getContentAsString()).contains("AUTH_104");

        assertThat(refresh(newA).getStatus()).isEqualTo(401);                       // 같은 기기의 새 토큰도 끊김
        assertThat(refresh(refreshValue(deviceB)).getStatus()).isEqualTo(200);      // 다른 기기는 유지
    }

    @Test
    @DisplayName("로그아웃: access token은 블랙리스트(즉시 401), refresh 쿠키 삭제")
    void logoutBlacklistsAccessToken() throws Exception {
        MockHttpServletResponse login = login(signup());

        MockHttpServletResponse logout = mvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, bearer(login))
                        .cookie(new Cookie("refreshToken", refreshValue(login))))
                .andExpect(status().isNoContent())
                .andReturn().getResponse();
        assertThat(logout.getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");

        mvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, bearer(login)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_004"));
        assertThat(refresh(refreshValue(login)).getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("비밀번호 틀리면 401 + 남은 횟수(4→1), 5번째 틀리면 바로 429, 그 뒤엔 맞는 비밀번호도 429 + Retry-After")
    void loginAttemptLimit() throws Exception {
        String email = signup();
        for (int i = 1; i <= 4; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"" + email + "\",\"password\":\"wrong-pass\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.remainingAttempts").value(5 - i));
        }
        MockHttpServletResponse fifth = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isTooManyRequests())
                .andReturn().getResponse();
        assertThat(Long.parseLong(fifth.getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
        MockHttpServletResponse blocked = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isTooManyRequests())
                .andReturn().getResponse();
        assertThat(Long.parseLong(blocked.getHeader(HttpHeaders.RETRY_AFTER))).isPositive();
    }

    @Test
    @DisplayName("남의 할일은 조회/수정/삭제 모두 404 (존재 여부도 숨김)")
    void cannotTouchOthersTodo() throws Exception {
        String owner = bearer(login(signup()));
        String other = bearer(login(signup()));
        String body = """
                {"title":"내 일정","startAt":"2026-12-01T10:00:00","endAt":"2026-12-01T11:00:00","priority":3}""";
        String created = mvc.perform(post("/api/todos").header(HttpHeaders.AUTHORIZATION, owner)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        mvc.perform(get("/api/todos/" + id).header(HttpHeaders.AUTHORIZATION, other)).andExpect(status().isNotFound());
        mvc.perform(put("/api/todos/" + id).header(HttpHeaders.AUTHORIZATION, other)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/todos/" + id).header(HttpHeaders.AUTHORIZATION, other)).andExpect(status().isNotFound());
        mvc.perform(get("/api/todos/" + id).header(HttpHeaders.AUTHORIZATION, owner)).andExpect(status().isOk());
    }

    // ---- helpers

    private String signup() throws Exception {
        String email = "it-" + UUID.randomUUID() + "@test.com";
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"nickname\":\"tester\"}"))
                .andExpect(status().isCreated());
        return email;
    }

    private MockHttpServletResponse login(String email) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse();
    }

    private MockHttpServletResponse refresh(String refreshToken) throws Exception {
        return mvc.perform(post("/api/auth/refresh").cookie(new Cookie("refreshToken", refreshToken)))
                .andReturn().getResponse();
    }

    private String bearer(MockHttpServletResponse login) throws Exception {
        return "Bearer " + json.readTree(login.getContentAsString()).get("accessToken").asString();
    }

    private static String refreshValue(MockHttpServletResponse response) {
        String header = response.getHeader(HttpHeaders.SET_COOKIE);
        return header.substring("refreshToken=".length(), header.indexOf(';'));
    }
}
