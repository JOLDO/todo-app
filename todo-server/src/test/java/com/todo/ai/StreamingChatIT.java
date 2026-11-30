package com.todo.ai;

import com.todo.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Flux;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 스트리밍 응답의 이벤트 순서/형식 + 대화 기억 저장 (가짜 ChatModel → 비용 없이 CI에서 실행)
@IntegrationTest
@Import(StreamingChatIT.FakeChatModelConfig.class)
class StreamingChatIT {

    @Autowired
    MockMvc mvc;
    @Autowired
    JsonMapper json;

    @Test
    @DisplayName("start → delta(조각들) → done 순서, done에는 합쳐진 전체 답변, 대화 기억에 저장")
    void streamsEventsInOrder() throws Exception {
        String token = loginNewUser();

        MvcResult started = mvc.perform(post("/api/chat/stream")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"안녕\"}"))
                .andExpect(request().asyncStarted())
                .andReturn();
        String body = mvc.perform(asyncDispatch(started))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);   // SSE는 항상 UTF-8 (charset 헤더 없음)

        int start = body.indexOf("event:start");
        int firstDelta = body.indexOf("event:delta");
        int done = body.indexOf("event:done");
        assertThat(start).isNotNegative();
        assertThat(firstDelta).isGreaterThan(start);
        assertThat(done).isGreaterThan(body.lastIndexOf("event:delta"));
        assertThat(body.split("event:delta", -1)).hasSize(4);   // 조각 3개
        assertThat(body).doesNotContain("event:error");

        String doneData = body.substring(done).lines()
                .filter(l -> l.startsWith("data:")).findFirst().orElseThrow().substring(5);
        var reply = json.readTree(doneData);
        assertThat(reply.get("reply").asString()).isEqualTo("안녕하세요, 무엇을 도와드릴까요?");

        String conversationId = reply.get("conversationId").asString();
        String history = mvc.perform(get("/api/chat/conversations/" + conversationId).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(history).contains("USER", "안녕", "ASSISTANT", "무엇을 도와드릴까요?");
    }

    private String loginNewUser() throws Exception {
        String email = "stream-" + UUID.randomUUID() + "@test.com";
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"password123\",\"nickname\":\"s\"}"));
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(login).get("accessToken").asString();
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeChatModelConfig {

        private static final List<String> CHUNKS = List.of("안녕하세요", ", 무엇을 ", "도와드릴까요?");

        @Bean
        @Primary
        ChatModel fakeChatModel() {
            return new ChatModel() {
                @Override
                public ChatResponse call(Prompt prompt) {
                    return response(String.join("", CHUNKS));
                }

                @Override
                public Flux<ChatResponse> stream(Prompt prompt) {
                    return Flux.fromIterable(CHUNKS).map(FakeChatModelConfig::response);
                }
            };
        }

        private static ChatResponse response(String text) {
            return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
        }
    }
}
