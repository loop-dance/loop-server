package org.sopt.loop.support;

import java.time.Clock;
import java.time.InstantSource;
import java.util.Map;
import org.sopt.loop.global.config.ClockConfig;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.context.ImportTestcontainers;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
@ImportTestcontainers
class TestConfig {
    /** static이라 Spring이 여러 번 떠도 PostgreSQL은 한 번만 뜬다. */
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18").withTmpFs(Map.of("/var/lib/postgresql", "rw"));

    @Bean
    @Primary
    Clock testClock() {
        return ((InstantSource) () -> IntegrationTest.now.atZone(ClockConfig.SEOUL).toInstant())
                .withZone(ClockConfig.SEOUL);
    }
}
