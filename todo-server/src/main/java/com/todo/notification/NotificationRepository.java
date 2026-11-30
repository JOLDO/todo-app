package com.todo.notification;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Optional<Notification> findByIdAndUserId(Long id, Long userId);

    /**
     * 최신순 목록. beforeId를 주면 그보다 오래된 것(커서 페이징: 다음 페이지 = 마지막 id를 beforeId로)
     * offset 페이징과 달리 새 알람이 들어와도 페이지가 밀리지 않음
     * :unreadOnly = false or n.read = false 전부 혹은 안읽은 목록
     * :beforeId is null or n.id < :beforeId 첫아이템 혹은 beforeid보다 작은 아이템들
     */
    @Query("""
            select n from Notification n
            where n.userId = :userId
              and (:unreadOnly = false or n.read = false)
              and (:beforeId is null or n.id < :beforeId)
            order by n.id desc
            """)
    List<Notification> findPage(@Param("userId") Long userId,
                                @Param("unreadOnly") boolean unreadOnly,
                                @Param("beforeId") Long beforeId,
                                Limit limit);   //페이지당 몇개씩 표현할지

    // SSE 재연결 시 놓친 알람 다시 보내기 (Last-Event-ID 이후)
    // select * from notification where user_id = :userId and id > :lastId order by id asc limit :limit
    List<Notification> findByUserIdAndIdGreaterThanOrderByIdAsc(Long userId, Long lastId, Limit limit);

    long countByUserIdAndReadFalse(Long userId);

    // 회원 탈퇴
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Notification n where n.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Notification n set n.read = true where n.userId = :userId and n.read = false")
    int markAllRead(@Param("userId") Long userId);
}
