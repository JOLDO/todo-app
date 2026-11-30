package com.todo.todo.event;

/**
 * 할일의 제목/내용/시간이 바뀌었거나 삭제됨 → 검색용 임베딩을 다시 맞춰야 함
 * 내용은 담지 않음: 받는 쪽이 커밋 후 DB에서 최신 상태를 다시 읽음 (연속 수정/삭제에도 마지막 상태로 수렴)
 */
public record TodoChangedEvent(Long todoId, Long userId) {
}
