package com.todo.ai.rag;

import com.todo.todo.Todo;
import com.todo.todo.TodoRepository;
import com.todo.todo.event.TodoChangedEvent;
import com.todo.user.event.UserWithdrawnEvent;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/**
 * 할일 ↔ 벡터 저장소(MariaDB VECTOR, bge-m3 1024차원) 동기화 + 의미 검색
 * - 임베딩은 Ollama 호출(수백 ms)이라 커밋 후 비동기: 할일 저장 API가 임베딩 때문에 느려지거나 실패하지 않음
 * - 실패해도 할일 자체는 이미 저장됨 → 로그만 남기고, 앱 시작 시 syncOnStartup이 빠진 것을 채움
 */
@Slf4j
@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(RagProperties.class)
public class TodoEmbeddingService {

    private final VectorStore vectorStore;
    private final TodoRepository todoRepository;
    private final RagProperties properties;
    private final JdbcTemplate jdbcTemplate;

    /*
    - 할일 테이블: id=12, title="헬스장 가기", content="하체 운동"
    - 벡터 테이블 (toDocument, 154행에서 만든 한 행):
    - id = "todo:12"로 만든 UUID (150행)
    - content = "헬스장 가기\n하체 운동" (144행)
    - metadata = {userId:3, todoId:12, startAt:..., priority:...}
    - embedding = bge-m3가 만든 숫자 1024개 [0.013, -0.042, ...]
    */
    @Value("${spring.ai.vectorstore.mariadb.table-name}")
    private String vectorTable;

    @Async  //다른 스레드에서 실행하고, 기다리지 않음
    @TransactionalEventListener   // 기본 AFTER_COMMIT: 롤백된 변경은 반영 안 함
    public void onTodoChanged(TodoChangedEvent event) {  // 할일이 추가/수정/삭제되면 호출
        try {
            todoRepository.findById(event.todoId()).ifPresentOrElse(
                    this::index,    // DB에 할일 있으면 → 벡터 만들어 저장(덮어쓰기)
                    () -> vectorStore.delete(List.of(documentId(event.todoId())))); // 없으면(삭제됨) → 벡터 삭제
        } catch (RuntimeException e) {
            log.error("임베딩 동기화 실패: todoId={}", event.todoId(), e);
        }
    }

    /**
     * 탈퇴: 이 사용자의 벡터 전부 삭제 (탈퇴 트랜잭션 안. 벡터 저장소도 같은 MariaDB의 JdbcTemplate이라 함께 롤백)
     * 할일 id로 지우지 않고 metadata의 userId로 지움 → 이벤트 유실로 남은 벡터까지 정리
     */
    @EventListener
    public void onUserWithdrawn(UserWithdrawnEvent event) {
        vectorStore.delete(new FilterExpressionBuilder().eq("userId", event.userId()).build()); //벡터테이블에서 userid가 event.userId()랑 같으면 삭제
    }

    public void index(Todo todo) {
        // add = INSERT ... ON DUPLICATE KEY UPDATE → 같은 id면 덮어씀(upsert)
        vectorStore.add(List.of(toDocument(todo))); //벡터테이블에 추가
        //toDocument()는 벡터테이블 형태로 만듦 이렇게 add를 하면 임베딩 값을 자동으로 넣어줌
    }

    /**
     * 의미 검색. userId 필터는 필수(남의 할일 제외). 반환: 할일 id (유사도 높은 순)
     * 호출하는 쪽은 이 id로 DB에서 다시 조회해야 함 (벡터에는 지난 내용이 남아 있을 수 있음)
     */
    public List<Long> search(Long userId, String query) {   //기본값 문법이 없기때문에 이렇게 연쇄적으로 만들어서 기본값을 넣어줌
        return search(userId, query, properties.topK());
    }

    public List<Long> search(Long userId, String query, int topK) {
        return search(userId, query, topK, properties.similarityThreshold());
    }

    // threshold를 따로 받는 버전: RAG 평가에서 하한 값을 바꿔 가며 튜닝할 때 사용
    public List<Long> search(Long userId, String query, int topK, double similarityThreshold) {
        SearchRequest request = SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(similarityThreshold)
                .filterExpression("userId == " + userId)    //해당 유저의 것만 검색요청
                .build();   //검색 조건 생성
        return vectorStore.similaritySearch(request).stream()   //유사도 검색 결과에서
                .map(doc -> ((Number) doc.getMetadata().get("todoId")).longValue()) //벡터테이블의 메타데이터의 todoId를 읽어옴
                .distinct() //중복제외
                .toList();
    }

    /**
     * 앱 시작 시 할일 ↔ 벡터 맞추기 (비동기 임베딩이 실패했거나, RAG 도입 전에 만든 할일 대비)
     * - 벡터가 없는 할일 → 임베딩 (reindexOnStartup=true면 전부 다시)
     * - 할일이 없어진 벡터 → 삭제
     */
    public double currentThreshold() {
        return properties.similarityThreshold();
    }

    @Async
    @EventListener(ApplicationReadyEvent.class) //앱시작후 서버 포트 열리면 자동으로 한번 실행
    public void syncOnStartup() {
        try {
            Set<String> vectorIds = new HashSet<>(jdbcTemplate.queryForList(
                    "select cast(id as char) from " + vectorTable, String.class));  //벡터 테이블의 id(할일id를 uuid로 바꾼것), id as char:id의 타입이 MariaDB UUID라서 문자열로 바꿔서 받아옴
            List<Todo> todos = todoRepository.findAll();    //모든 할일 가져옴
            Set<String> todoDocIds = new HashSet<>();
            int indexed = 0;
            int failed = 0;
            for (Todo todo : todos) {
                String docId = documentId(todo.getId());    //할일의 id를 uuid로 변경
                todoDocIds.add(docId);  //추가
                if (properties.reindexOnStartup() || !vectorIds.contains(docId)) {  //앱 시작시 모든 할일 임배딩(모델 변경시) 혹은 벡터테이블의 id에 임배딩되지 않은 할일 id가 없다면
                    try {
                        index(todo);    //벡터테이블에 추가
                        indexed++;
                    } catch (RuntimeException e) {
                        failed++;
                        log.error("임베딩 실패: todoId={}", todo.getId(), e);
                    }
                }
            }
            List<String> orphans = vectorIds.stream().filter(id -> !todoDocIds.contains(id)).toList();  //할일에는 없는데 벡터테이블에만 있는것
            if (!orphans.isEmpty()) {
                vectorStore.delete(orphans);
            }
            log.info("임베딩 동기화: 할일 {}건, 새로 임베딩 {}건(실패 {}건), 고아 벡터 삭제 {}건",
                    todos.size(), indexed, failed, orphans.size());
        } catch (RuntimeException e) {
            log.error("임베딩 동기화 실패 (Ollama/DB 확인)", e);
        }
    }

    // 임베딩할 텍스트: 의미가 담긴 제목 + 내용만 (날짜/중요도는 숫자라 벡터보다 조건 검색이 정확)
    static String embeddingText(Todo todo) {
        String content = todo.getContent() == null || todo.getContent().isBlank() ? "" : "\n" + todo.getContent().strip();
        return todo.getTitle() + content;   //타이틀과 내용을 줄바꿈문자를 이용해 붙임
    }

    // 벡터 테이블 id는 UUID 타입 → 할일 id로 항상 같은 UUID를 만들어 upsert/delete 대상으로 사용
    static String documentId(Long todoId) { //할일 id를 항상 같은 uuid로 변경
        return UUID.nameUUIDFromBytes(("todo:" + todoId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    // spring.ai.vectorstore.mariadb.initialize-schema=true로인해 벡터테이블은 정해진 형태로 만들어짐
    private static Document toDocument(Todo todo) {
        return Document.builder()
                .id(documentId(todo.getId()))
                .text(embeddingText(todo))
                .metadata(Map.of(
                        "userId", todo.getUserId(),
                        "todoId", todo.getId(),
                        "startAt", todo.getStartAt().toString(),
                        "priority", todo.getPriority()))
                .build();
    }
}
