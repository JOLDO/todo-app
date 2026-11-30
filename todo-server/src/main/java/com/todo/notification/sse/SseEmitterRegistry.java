package com.todo.notification.sse;

import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 이 서버에 연결된 SSE 연결 보관 (userId → 연결 목록, 탭마다 1개)
 * 서버가 여러 대면 각자 자기 연결만 가짐 → 9단계에서 Redis pub/sub으로 모든 서버에 전달
 */
@Slf4j
@Component
public class SseEmitterRegistry {

    // access token(30분)과 맞춤: 끊기면 클라이언트가 새 토큰으로 재연결
    private static final long TIMEOUT_MS = Duration.ofMinutes(30).toMillis();
    // 한 사용자가 탭을 무한정 열어 서버 자원을 잡아먹지 않도록
    private static final int MAX_CONNECTIONS_PER_USER = 5;

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>(); //여러 유저의 연결선들

    public SseEmitter register(Long userId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);    //브라우저 탭과 30분 타임아웃 연결
        //userEmitters는 emitters의 userId 리스트를 참조함 → userEmitters에 add/remove하면 emitters의 그 리스트도 같이 바뀜
        List<SseEmitter> userEmitters = emitters.computeIfAbsent(userId, id -> new CopyOnWriteArrayList<>());   //userid목록이 있으면 꺼내고 없으면 빈리스트를 만들어 넣음

        // 너무 많으면 가장 오래된 연결부터 닫음
        while (userEmitters.size() >= MAX_CONNECTIONS_PER_USER) {   //5개 이상이라면
            SseEmitter oldest = userEmitters.removeFirst(); //오래된 것부터 지움
            oldest.complete();  //오래된 연결을 닫음
        }
        userEmitters.add(emitter);

        // Runnable a = () -> aa(); aa라는 함수를 등록해 놓음
        //a.run() aa라는 함수를 이때 실행
        // 정상 종료 / 타임아웃 / 오류 모두 목록에서 제거 (안 하면 메모리 누수)
        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);   //Runnable 콜백(정상 종료시 remove실행)
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        return emitter;
    }

    /** 이 서버에 연결된 해당 사용자의 모든 탭에 전송 */
    public void sendToUser(Long userId, String eventName, String eventId, Object data) {  //알람 시간이 되면 호출
        List<SseEmitter> userEmitters = emitters.get(userId);   //userid의 연결리스트 꺼냄
        if (userEmitters == null) {
            return;   // 지금 접속 안 함 → DB에는 저장돼 있으니 다음 접속 때 목록/재전송으로 확인
        }
        for (SseEmitter emitter : userEmitters) {
            send(userId, emitter, SseEmitter.event().name(eventName).id(eventId).data(data));
        }
    }

    public void send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);    //실재 연결선을 통해 sse내용을 보냄
        } catch (IOException | IllegalStateException e) {
            // 클라이언트가 이미 끊김
            remove(userId, emitter);
            emitter.completeWithError(e);
        }
    }

    /**
     * heartbeat: 아무것도 안 보내면 프록시/로드밸런서가 연결을 끊고,
     * 서버도 클라이언트가 떠난 걸 모름 → 주기적으로 주석(:ping)을 보내서 둘 다 해결
     */
    @Scheduled(fixedRate = 25_000)
    public void heartbeat() {   //지금 sse로 연결이 되어 있는지 확인하는 함수 25초마다 전체 에미터로 ping로그를 보냄
        emitters.forEach((userId, userEmitters) ->
                userEmitters.forEach(emitter -> send(userId, emitter, SseEmitter.event().comment("ping"))));
    }

    /** 탈퇴한 사용자의 연결을 모두 닫음 (이 서버에 있는 것만. 다른 서버의 연결은 재연결 시 토큰 무효로 막힘) */
    public void closeAll(Long userId) {
        List<SseEmitter> userEmitters = emitters.remove(userId);
        if (userEmitters != null) {
            userEmitters.forEach(SseEmitter::complete);
        }
    }

    public int connectionCount() {
        return emitters.values().stream().mapToInt(List::size).sum();
    }

    private void remove(Long userId, SseEmitter emitter) {
        emitters.computeIfPresent(userId, (id, list) -> {   //userId인 key가 있으면
            list.remove(emitter);   //거기서 지정한 연락선을 제거 해줌
            return list.isEmpty() ? null : list;   // 빈 목록은 맵에서 제거
        });
    }
}
