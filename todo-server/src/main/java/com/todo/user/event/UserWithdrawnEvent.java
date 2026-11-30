package com.todo.user.event;

/**
 * 회원 탈퇴. 각 모듈이 이 이벤트를 받아 자기 데이터를 지움 (UserService가 모든 저장소를 알 필요 없음)
 * - DB 삭제: @EventListener → 탈퇴 트랜잭션 안에서 실행, 하나라도 실패하면 전부 롤백
 * - Redis/SSE 정리: @TransactionalEventListener(AFTER_COMMIT) → 탈퇴가 확정된 뒤에만
 */
public record UserWithdrawnEvent(Long userId, String email) {
}
