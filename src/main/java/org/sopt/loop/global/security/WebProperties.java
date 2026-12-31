package org.sopt.loop.global.security;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** 브라우저에서 이 서버를 부를 수 있는 웹 주소. */
@Validated
@ConfigurationProperties("loop.web")
record WebProperties(@NotEmpty List<String> origins) {}
