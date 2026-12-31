package org.sopt.loop;

import java.util.TimeZone;
import org.sopt.loop.global.config.ClockConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// 쓰지 않는 기본 계정을 만들고 비밀번호를 로그에 찍는 설정이라 뺀다
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class LoopApplication {
    public static void main(String[] args) {
        // DB 접속이 JVM의 시간대를 따른다. 서버가 UTC여도 SQL의 now()가 한국 시각이 되게 한다
        TimeZone.setDefault(TimeZone.getTimeZone(ClockConfig.SEOUL));
        SpringApplication.run(LoopApplication.class, args);
    }
}
