package com.todo.ai;

import com.todo.ai.action.PendingActionRepository;
import com.todo.ai.conversation.ChatConversationRepository;
import com.todo.ai.guard.ChatRateLimiter;
import com.todo.ai.guard.ChatUsageLogRepository;
import com.todo.ai.guard.ToolCallLogRepository;
import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 탈퇴: 챗봇 데이터 삭제
 * - 대화 기억은 Spring AI 테이블(SPRING_AI_CHAT_MEMORY)에 있고 userId 컬럼이 없음 → 우리 대화 목록에서 id를 찾아 하나씩 지움
 *   (JDBC 저장소라 탈퇴 트랜잭션에 같이 묶임)
 * - 확인 대기, 도구 호출 로그, 사용량 로그도 개인 데이터라 함께 삭제
 */
@SuppressWarnings("removal")   // ChatMemory: Spring AI 2.1 deprecated (ChatService 참고)
@Component
@RequiredArgsConstructor
public class ChatAccountListener {

    private final ChatConversationRepository conversationRepository;
    private final ChatMemory chatMemory;
    private final PendingActionRepository pendingActionRepository;
    private final ToolCallLogRepository toolCallLogRepository;
    private final ChatUsageLogRepository usageLogRepository;
    private final ChatRateLimiter rateLimiter;

    @EventListener
    public void deleteChatData(UserWithdrawnEvent event) {
        Long userId = event.userId();
        conversationRepository.findIdsByUserId(userId).forEach(chatMemory::clear);  //메모리에서 대화내용지우고
        conversationRepository.deleteAllByUserId(userId);   //대화창 지우고
        pendingActionRepository.deleteAllByUserId(userId);  //확인 대기지우고
        toolCallLogRepository.deleteAllByUserId(userId);    //툴 부른 로그 지우고(ai가 실행한도구)
        usageLogRepository.deleteAllByUserId(userId);   //채팅 사용이력 로그 지우기(토큰사용량)
    }

    @TransactionalEventListener
    public void resetCounters(UserWithdrawnEvent event) {
        rateLimiter.reset(event.userId());
    }   //채팅 하루 사용량 없앰
}
