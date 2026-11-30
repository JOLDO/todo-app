package com.todo.notification.fcm;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {

    // 등록할 때 이미 있는 기기인지 확인 (있으면 reassign, 없으면 create)
    Optional<DeviceToken> findByToken(String token);

    // 알람 보낼 때: 이 사용자의 모든 기기
    List<DeviceToken> findAllByUserId(Long userId);

    // 로그아웃(그 기기만) / FCM이 "없는 토큰"이라고 할 때 (앱 삭제된 기기)
    // JPA 기본 함수인 save(), delete()는 자동으로 트랜잭션이 붙어 있어서 안 붙여도 되고,
    // @Query로 쓴 JPA의 update와 delete, 그리고 QueryDSL의 데이터 변경 쿼리는 트랜잭션 안에서 실행돼야 함 (함수나 부르는 쪽에 @Transactional)
    // @Query로 쓴 JPA의 delete와 update에는 @Modifying을 붙여야 함
    @Transactional
    @Modifying  //jpa
    @Query("delete from DeviceToken d where d.token = :token")
    int deleteByToken(@Param("token") String token);

    // 비밀번호 변경 / 탈퇴: 모든 기기
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from DeviceToken d where d.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);
}
