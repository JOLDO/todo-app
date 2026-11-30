package com.todo.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ChatClientConfig {

    // 대화창마다 최근 몇 개 메시지를 기억할지 (질문 1개, 답 1개가 각각 1개)
    private static final int MAX_MESSAGES = 20;

    /**
     * 대화 기억: 대화창마다 최근 MAX_MESSAGES개만 남김 (저장소는 Spring AI가 자동으로 만든 JDBC, SPRING_AI_CHAT_MEMORY 테이블)
     * 이 빈이 있으면 Spring AI 자동 설정의 ChatMemory(기본 20개)는 만들어지지 않음 (@ConditionalOnMissingBean)
     */
    @SuppressWarnings("removal")   // ChatMemory: 2.1 deprecated, 3.0에서 spring-ai-session으로 교체 예정
    @Bean
    public ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(MAX_MESSAGES)
                .build();
    }

    /**
     * ChatMemory: 위의 chatMemory 빈 (최근 20개 메시지 창 + JDBC 저장소 SPRING_AI_CHAT_MEMORY)
     * MessageChatMemoryAdvisor: 요청 전에 이전 대화를 붙이고, 응답 후에 이번 질문/답을 저장
     * 모델/최대 토큰은 application.properties의 spring.ai.anthropic.chat.*
     */
    @SuppressWarnings("removal")   // ChatMemory: 2.1 deprecated, 3.0에서 spring-ai-session으로 교체 예정
    @Bean
    public ChatClient chatClient(ChatClient.Builder builder, ChatMemory chatMemory) {
        return builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }
}
