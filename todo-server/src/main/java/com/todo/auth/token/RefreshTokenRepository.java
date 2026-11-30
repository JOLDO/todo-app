package com.todo.auth.token;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {

    // 같은 토큰으로 동시에 refresh 요청이 와도 하나씩 처리되도록 행 잠금
    @Lock(LockModeType.PESSIMISTIC_WRITE)   //비관적 잠금(읽기, 쓰기 잠금)
    @Query("select r from RefreshToken r where r.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // 재사용 감지 / 로그아웃 시 그 기기(family)만 끊음. 다른 기기 로그인은 유지
    @Modifying(flushAutomatically = true, clearAutomatically = true)    //쿼리로 select가 아닌 delete나 update를 한다면 꼭 붙여야 하는 어노테이션
    @Query("delete from RefreshToken r where r.familyId = :familyId")
    int deleteAllByFamilyId(@Param("familyId") String familyId);

    // 비밀번호 변경 / 탈퇴: 모든 기기의 refresh token 삭제
    // flushAutomatically: 쿼리 전에 아직 DB에 안 쓴 변경(예: 바뀐 비밀번호)을 먼저 씀.
    // clearAutomatically: 쿼리 후에 영속성 컨텍스트(임시 변경 내용)를 없앰 즉, 변경할게 있으면 delete전에 할것
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from RefreshToken r where r.userId = :userId")
    int deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from RefreshToken r where r.expiresAt < :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
