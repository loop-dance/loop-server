package org.sopt.loop.domain.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.security.LoginCookies;
import org.sopt.loop.global.security.LoginRole;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 내 PC에서 카카오 없이 로그인한다. 켜는 설정이 application-local.yml에만 있고, 서버에 올리는 jar에는 그 파일이 없다. */
@Tag(name = "LocalLogin", description = "내 PC 전용 로그인")
@ConditionalOnBooleanProperty("loop.login.local-login")
@RestController
@RequiredArgsConstructor
public class LocalLoginController {
    private final LoginCookies loginCookies;

    @Operation(summary = "카카오 없이 로그인")
    @PostMapping("/auth/local/{memberId}/{role}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void loginLocally(@PathVariable Long memberId, @PathVariable LoginRole role, HttpServletResponse http) {
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.login(memberId, role));
    }
}
