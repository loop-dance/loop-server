package org.sopt.loop;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** 설정이 틀리거나 엔티티와 테이블이 어긋나 앱이 켜지지 않는 것을 잡는다. */
@SpringBootTest
@ActiveProfiles("test")
@Import(LoopApplicationTest.DbConfig.class)
class LoopApplicationTest {

    @Test
    void 앱이_켜진다() {}

    @TestConfiguration(proxyBeanMethods = false)
    static class DbConfig {
        @Bean
        @ServiceConnection
        PostgreSQLContainer postgres() {
            return new PostgreSQLContainer("postgres:18");
        }
    }
}
