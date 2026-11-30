package com.todo;

import com.todo.support.IntegrationTest;
import org.junit.jupiter.api.Test;

// 전체 설정(보안, JPA, Redis, Spring AI, 스케줄러 등)이 실제 MariaDB/Redis와 함께 뜨는지
@IntegrationTest
class TodoApplicationTests {

    @Test
    void contextLoads() {
    }
}
