package com.todo.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * 통합 테스트용 실제 MariaDB / Redis 컨테이너 (compose.yaml과 같은 버전)
 * H2 같은 대체 DB가 아니라 진짜 MariaDB라서 FOR UPDATE SKIP LOCKED, VECTOR 타입까지 그대로 검증
 * @ServiceConnection: 컨테이너 주소/계정을 Spring 설정에 자동 연결
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    @Bean
    @ServiceConnection
    MariaDBContainer mariadb() {
        return new MariaDBContainer(DockerImageName.parse("mariadb:12.1"))
                .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_unicode_ci");
    }

    @Bean
    @ServiceConnection(name = "redis")
    GenericContainer<?> redis() {
        return new GenericContainer<>(DockerImageName.parse("redis:8.2")).withExposedPorts(6379);
    }
}
