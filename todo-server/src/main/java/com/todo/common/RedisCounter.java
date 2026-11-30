package com.todo.common;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Redis 고정 윈도우 카운터 (LoginAttemptLimiter, ChatRateLimiter 공용)
 * INCR과 EXPIRE를 한 번에(원자적으로). 따로 하면 그 사이 서버가 죽었을 때 만료 없는 키가 남음
 * 키가 여러 개여도 스크립트 하나로 돌아서 도중에 다른 요청이 끼어들지 않음 (단, Redis는 롤백이 없어서 중간에 에러 나면 앞의 INCR은 남음)
 */
@Component
@RequiredArgsConstructor
public class RedisCounter {

    // 처음 세는 키(count == 1)일 때만 만료 시간을 건다 → 윈도우 시작 시점 고정
    // INCR은 해당 키의 값을 1 올림 (없으면 0에서 시작)
    // EXPIRE은 i번째 키에 i번째 ttl(초)을 만료시간으로 건다 (KEYS[i] ↔ ARGV[i])
    // 키 순서대로 올린 뒤의 값들을 반환
    @SuppressWarnings("rawtypes")   //반환 타입 List<Long>.class는 문법상 불가 → List.class(raw type)를 쓸 수밖에 없어서 뜨는 경고를 숨김
    private static final RedisScript<List> INCREMENT_SCRIPT = RedisScript.of("""
            local counts = {}
            for i = 1, #KEYS do
                local c = redis.call('INCR', KEYS[i])
                if c == 1 then
                    redis.call('EXPIRE', KEYS[i], ARGV[i])
                end
                counts[i] = c
            end
            return counts
            """, List.class);

    private final StringRedisTemplate redisTemplate;

    /**
     * 여러 키를 Redis 한 번 호출로 1씩 올림 (키마다 ttl 다르게 가능). 키 순서대로 올린 뒤의 값
     * 순서가 유지되는 LinkedHashMap만 받음 (HashMap, Map.of는 순서 보장 안 됨)
     */
    @SuppressWarnings("unchecked")  // raw List를 List<Long>으로 받을 때 타입 확인이 안 된다는 경고를 숨김 (Lua 숫자는 항상 Long으로 와서 안전)
    public List<Long> incrementAll(LinkedHashMap<String, Duration> ttlByKey) {
        List<String> keys = new ArrayList<>(ttlByKey.keySet()); //맵에서 키 들을 꺼냄
        Object[] ttls = ttlByKey.values().stream()
                .map(ttl -> String.valueOf(ttl.toSeconds()))    //값들을 꺼내서 초로 만들고 스트링으로 변경
                .toArray(); //Object는 가변인자라서 배열로 받게 되어있음
        // redisTemplate.execute(스크립트, 키 리스트, 값 리스트);  //키/값 리스트[0] => KEYS/ARGV[1], 키/값 리스트[1] => KEYS/ARGV[2]
        List<Long> counts = redisTemplate.execute(INCREMENT_SCRIPT, keys, ttls);
        return counts != null ? counts : Collections.nCopies(keys.size(), 0L);  //nCopies(2, 0L) -> [0,0]
    }

    /** key를 1 올리고 올린 뒤의 값을 돌려줌. 처음 생긴 키면 ttl 뒤 만료 */
    public long increment(String key, Duration ttl) {
        LinkedHashMap<String, Duration> ttlByKey = new LinkedHashMap<>();
        ttlByKey.put(key, ttl);
        return incrementAll(ttlByKey).getFirst();
    }

    /** 지금 횟수. 키가 없으면(만료됐거나 센 적 없음) 0 */
    public long get(String key) {
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0;
    }

    /** 만료까지 남은 시간. 키가 없거나(-2) 만료가 안 걸려 있으면(-1) Duration.ZERO */
    public Duration timeToLive(String key) {
        Long seconds = redisTemplate.getExpire(key);
        return (seconds != null && seconds > 0) ? Duration.ofSeconds(seconds) : Duration.ZERO;
    }

    /** 카운터 삭제 (없는 키는 그냥 무시) */
    public void delete(String... keys) {
        redisTemplate.delete(List.of(keys));
    }
}
