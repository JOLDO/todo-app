package com.todo.ai;

import com.todo.ai.conversation.ChatConversation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ChatPromptTest {

    @Test
    @DisplayName("달력: 지난주 월요일부터 5주, 오늘 표시, 요일 정확")
    void calendar() {
        String calendar = ChatService.calendar(LocalDate.of(2026, 11, 24));   // 화요일

        assertThat(calendar.lines()).hasSize(5);
        assertThat(calendar.lines().findFirst().orElseThrow()).startsWith("지난주: 11/16(월)");
        assertThat(calendar).contains("11/24(화)=오늘", "11/27(금)", "11/30(월)", "12/20(일)");
    }

    @Test
    @DisplayName("시스템 프롬프트에 현재 시각과 요일")
    void systemPrompt() {
        String prompt = ChatService.systemPrompt(LocalDateTime.of(2026, 11, 24, 13, 20, 45), java.util.List.of());

        assertThat(prompt).contains("현재 시각: 2026-11-24 13:20 (화)");
    }

    @Test
    @DisplayName("대화 제목은 첫 메시지 한 줄, 50자 넘으면 자름")
    void conversationTitle() {
        LocalDateTime now = LocalDateTime.now();
        assertThat(ChatConversation.start(1L, "  내일   치과\n예약  ", now).getTitle()).isEqualTo("내일 치과 예약");
        assertThat(ChatConversation.start(1L, "가".repeat(80), now).getTitle()).hasSize(50).endsWith("…");
    }
}
