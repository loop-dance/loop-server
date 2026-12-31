package org.sopt.loop.global.security;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** 서명 키는 32자보다 짧으면 첫 로그인에서 실패하므로 시작할 때 막는다. secureCookie는 내 PC에서만 끈다. */
@Validated
@ConfigurationProperties("loop.login")
record LoginProperties(@NotNull @Size(min = 32) String secret, @NotNull Boolean secureCookie) {}
