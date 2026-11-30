package com.todo.ai.conversation;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, String> {

    Optional<ChatConversation> findByIdAndUserId(String id, Long userId);

    List<ChatConversation> findByUserIdOrderByUpdatedAtDesc(Long userId, Limit limit);

    // 회원 탈퇴: 대화 기억(Spring AI 테이블)을 지우려면 대화 id가 먼저 필요
    @Query("select c.id from ChatConversation c where c.userId = :userId")
    List<String> findIdsByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ChatConversation c where c.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}
