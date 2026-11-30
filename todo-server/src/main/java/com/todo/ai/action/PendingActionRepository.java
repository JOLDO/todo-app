package com.todo.ai.action;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PendingActionRepository extends JpaRepository<PendingAction, String> {

    // 버튼 연타 / 동시 요청에도 한 번만 실행되도록 행 잠금  //비관적 잠금
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PendingAction p where p.id = :id and p.userId = :userId")
    Optional<PendingAction> findForUpdate(@Param("id") String id, @Param("userId") Long userId);

    // 이 대화에서 아직 유효한 확인 대기 → 시스템 프롬프트에 넣음 (도구 결과는 대화 기억에 안 남으므로)
    @Query("""
            select p from PendingAction p
            where p.userId = :userId and p.conversationId = :conversationId
              and p.executedAt is null and p.expiresAt > :now
            order by p.createdAt
            """)
    List<PendingAction> findActive(@Param("userId") Long userId, @Param("conversationId") String conversationId,
                                   @Param("now") LocalDateTime now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PendingAction p where p.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from PendingAction p where p.expiresAt < :before")
    int deleteExpiredBefore(@Param("before") LocalDateTime before);
}
