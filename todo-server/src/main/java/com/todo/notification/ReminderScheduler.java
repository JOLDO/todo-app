package com.todo.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReminderScheduler {

    private final ReminderService reminderService;

    // fixedDelay: 이전 실행이 끝난 뒤 N ms 후 다시 실행 → 처리가 오래 걸려도 겹쳐 돌지 않음
    @Scheduled(fixedDelayString = "${reminder.poll-interval-ms:10000}")
    public void run() {
        try {
            int total = 0;
            int processed;
            // 한 번에 BATCH_SIZE씩, 묶음마다 별도 트랜잭션 (잠금을 오래 잡지 않음)
            do {
                processed = reminderService.dispatchDue();
                total += processed;
            } while (processed == ReminderService.BATCH_SIZE);  //100개까지 읽어옴
            if (total > 0) {
                log.info("알람 처리 {}건", total);
            }
        } catch (Exception e) {
            // 예외가 나도 다음 주기에 다시 시도 (notified=false로 남아 있으므로 유실 없음)
            log.error("알람 처리 실패", e);
        }
    }
}
