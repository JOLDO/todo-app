package com.todo.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 통합 테스트 공통: 실제 MariaDB/Redis 컨테이너 + 가짜 임베딩 + test 프로필 + MockMvc
 * 설정이 같으면 Spring이 컨텍스트(와 컨테이너)를 테스트 클래스 사이에서 재사용
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, FakeEmbeddingConfig.class})
public @interface IntegrationTest {
}
