package com.todo.todo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

// TodoRepositoryCustom: QueryDSL로 직접 구현한 메서드(countByPriority) → TodoRepositoryCustomImpl
public interface TodoRepository extends JpaRepository<Todo, Long>, TodoRepositoryCustom {

    // 회원 탈퇴
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Todo t where t.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    // 항상 userId를 같이 조건에 → 다른 사람 할일은 "없는 것"과 똑같이 취급
    Optional<Todo> findByIdAndUserId(Long id, Long userId);

    /**
     * 알람 보낼 할일을 잠그면서 조회.
     * for update: 조회한 행 잠금(두 서버가 같은 할일 집는 것 방지)
     * skip locked: 다른 서버가 처리 중인 행은 기다리지 않고 건너뜀 → 서버끼리 나눠서 처리(서버 하나일땐 차이 없음)
     * FOR UPDATE SKIP LOCKED: 다른 서버(스케줄러)가 이미 잠근 행은 기다리지 않고 건너뜀
     * → 서버 여러 대가 동시에 돌아도 같은 할일을 두 번 집지 않고, 서로 막히지도 않음 (MariaDB 10.6+)
     * idx_todo_remind(notified, remind_at) 인덱스를 탐
     * - auth: 요청마다 자기 토큰 행의 결과가 꼭 필요해요. 그래서 잠겨 있으면 기다려요.
     * - 알람: 공용 작업 목록이라 누가 처리하든 한 번만 처리되면 돼요. 남이 잡은 행은 볼 필요가 없어서 건너뛰어요.
     */
    //알람시간이 지났는데 알람이 가지 않은것
    @Query(value = """
            select * from todo
            where notified = false and remind_at <= :now
            order by remind_at
            limit :limit
            for update skip locked
            """, nativeQuery = true)
    List<Todo> findDueRemindersForUpdate(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /**
     * 기간과 겹치는 할일 조회 (from~to 사이에 걸쳐 있으면 포함: end > from AND start < to).
     * 조건이 null이면 그 조건은 무시
     */
    @Query("""
            select t from Todo t
            where t.userId = :userId
              and (:from is null or t.endAt > :from)
              and (:to is null or t.startAt < :to)
              and (:priority is null or t.priority = :priority)
              and (:completed is null or t.completed = :completed)
            order by t.startAt asc, t.id asc
            """)
    List<Todo> search(@Param("userId") Long userId,
                      @Param("from") LocalDateTime from,
                      @Param("to") LocalDateTime to,
                      @Param("priority") Integer priority,
                      @Param("completed") Boolean completed);
}
