package org.sopt.loop.domain.auth.client;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("loop.kakao")
record KakaoProperties(@NotBlank String clientId, @NotBlank String clientSecret, @NotBlank String adminKey) {}
