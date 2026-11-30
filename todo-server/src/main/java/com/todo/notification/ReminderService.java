package com.todo.notification;

import com.todo.notification.dto.NotificationCreatedEvent;
import com.todo.notification.dto.NotificationResponse;
import com.todo.todo.Todo;
import com.todo.todo.TodoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderService {

    public static final int BATCH_SIZE = 100;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final TodoRepository todoRepository;
    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    /**
     * 알람 시각이 된 할일을 한 묶음 처리. 반환값 = 처리한 할일 수 (BATCH_SIZE면 더 남았을 수 있음)
     * 조회(SKIP LOCKED) → 알람 저장 → notified=true 가 한 트랜잭션 → 서버가 여러 대여도 같은 할일을 두 번 못 집음
     */
    @Transactional
    public int dispatchDue() {
        LocalDateTime now = LocalDateTime.now(clock);   //시간은 clockconfig에 한국시간으로 설정해놓음(서버가 어디든 시간을 고정할수 있음)
        List<Todo> due = todoRepository.findDueRemindersForUpdate(now, BATCH_SIZE); //알람시간이 지났는데 알람이 가지 않은것

        for (Todo todo : due) {
            todo.markNotified();
            // 이미 완료했거나 일정이 끝난 할일은 보내지 않고 처리 완료로만 표시 (서버가 오래 꺼져 있던 경우 등)
            if (todo.isCompleted() || !now.isBefore(todo.getEndAt())) { // 이미 완료했거나 일정이 끝난(지금 >= 종료 시각) 할일은 알림 안 보냄
                continue;
            }
            Notification notification = notificationRepository.save(Notification.reminder(
                    todo.getUserId(), todo.getId(), todo.getTitle(), message(todo, now), todo.getRemindAt(), now));
            eventPublisher.publishEvent(    //알림을 보냄
                    new NotificationCreatedEvent(todo.getUserId(), NotificationResponse.from(notification)));
        }
        return due.size();
    }

    /** 남은 시간은 설정값(N분 전)이 아니라 실제 남은 시간 기준 → 늦게 만든 할일, 늦게 처리된 알람도 정확한 문구 */
    static String message(Todo todo, LocalDateTime now) {
        String start = todo.getStartAt().format(TIME);
        long secondsLeft = Duration.between(now, todo.getStartAt()).toSeconds();
        if (secondsLeft <= 0) { //이미 시작 남은 초가 음수라서
            return "'%s' 일정이 진행 중입니다. (%s 시작)".formatted(todo.getTitle(), start);
        }
        long minutesLeft = (secondsLeft + 59) / 60;   // 올림: 30초 남았으면 "1분 후"
        return "'%s' 일정이 %s 후 시작됩니다. (%s)".formatted(todo.getTitle(), humanize(minutesLeft), start);    //시작 전이라는 메시지
    }

    private static String humanize(long minutes) {
        if (minutes < 60) {
            return minutes + "분";
        }
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours < 24) {
            return rest == 0 ? hours + "시간" : hours + "시간 " + rest + "분";
        }
        long days = hours / 24;
        long restHours = hours % 24;
        return restHours == 0 ? days + "일" : days + "일 " + restHours + "시간";
    }
}
