package com.todo.ai.guard;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ToolCallLogRepository extends JpaRepository<ToolCallLog, Long> {

    List<ToolCallLog> findByConversationIdOrderByIdAsc(String conversationId);

    // 회원 탈퇴 (감사 로그도 개인 데이터라 함께 삭제)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ToolCallLog l where l.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}
