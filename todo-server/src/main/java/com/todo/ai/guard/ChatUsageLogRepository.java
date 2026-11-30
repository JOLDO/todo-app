package com.todo.ai.guard;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatUsageLogRepository extends JpaRepository<ChatUsageLog, Long> {

    // 회원 탈퇴 (감사 로그도 개인 데이터라 함께 삭제)
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ChatUsageLog l where l.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}
