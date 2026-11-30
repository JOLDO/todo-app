package com.todo.todo;

import com.todo.user.event.UserWithdrawnEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// 탈퇴: 할일 삭제 (탈퇴 트랜잭션 안). 임베딩은 TodoEmbeddingService, 알람은 NotificationAccountListener가 각자 삭제
@Component
@RequiredArgsConstructor
public class TodoAccountListener {

    private final TodoRepository todoRepository;

    @EventListener
    public void onWithdrawn(UserWithdrawnEvent event) {
        todoRepository.deleteAllByUserId(event.userId());
    }
}
