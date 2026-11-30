package com.todo.ai.guard;

import com.todo.common.ErrorCode;
import com.todo.common.RateLimitException;
import com.todo.common.RedisCounter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 사용자별 하루 채팅 횟수 제한 (LLM 비용 폭주 / 남용 방지). 한국 시간 자정에 초기화
 * Redis 카운터라 서버가 여러 대여도 한도가 공유됨
 */
@Component
public class ChatRateLimiter {

    private static final String KEY_PREFIX = "chat:daily:";
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;

    private final Clock clock;
    private final int dailyLimit;
    private final RedisCounter redisCounter;

    public ChatRateLimiter(Clock clock, RedisCounter redisCounter,
                           @Value("${chat.daily-limit:100}") int dailyLimit) {
        this.clock = clock;
        this.redisCounter = redisCounter;
        this.dailyLimit = dailyLimit;   //하루 채팅 가능 횟수
    }

    // 탈퇴: 오늘/어제 카운터 삭제 (키 TTL(살아있는 시간 time to live)이 2일이라 그 이전 것은 이미 없음) 2일이라서 오늘이나 어제의 키 밖에 없음
    public void reset(Long userId) {
        LocalDate today = LocalDate.now(clock);
        redisCounter.delete(KEY_PREFIX + userId + ":" + today.format(DAY),
                KEY_PREFIX + userId + ":" + today.minusDays(1).format(DAY));
    }

    /** 이번 요청을 1회로 세고, 한도를 넘으면 429 (Retry-After = 자정까지 남은 초). 통과하면 오늘 남은 횟수를 돌려줌 */
    public long acquire(Long userId) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        String key = KEY_PREFIX + userId + ":" + today.format(DAY);
        // 이틀 뒤 만료: 날짜가 바뀌면 새 키를 쓰므로 옛 키는 그냥 사라지게
        long count = redisCounter.increment(key, Duration.ofDays(2)); //redis에 2일로 만료 기간을 잡아줌
        if (count > dailyLimit) {
            long untilMidnight = Duration.between(now, today.plusDays(1).atStartOfDay()).toSeconds();   //지금부터 자정까지 남은 시간
            throw new RateLimitException(ErrorCode.CHAT_DAILY_LIMIT, Math.max(1, untilMidnight));   //최소 1이상의 값이 들어가게 해서 에러코드와 남은 시간을 예외로 날림
        }
        return dailyLimit - count;  // 이번 요청까지 센 뒤 남은 횟수 (한도에 딱 닿았으면 0)
    }
}
