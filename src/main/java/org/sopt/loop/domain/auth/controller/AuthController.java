package org.sopt.loop.domain.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.auth.dto.LoginRequest;
import org.sopt.loop.domain.auth.dto.LoginResponse;
import org.sopt.loop.domain.auth.dto.LoginResult;
import org.sopt.loop.domain.auth.service.AuthService;
import org.sopt.loop.domain.member.dto.MemberAuth;
import org.sopt.loop.global.security.LoginCookies;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "로그인")
@RestController
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final LoginCookies loginCookies;

    @Operation(
            summary = "카카오 로그인",
            description =
                    "카카오가 준 인가 코드를 그대로 보낸다. 처음 온 사람이면 signupRequired가 true다. AUTH_CODE_EXPIRED, 카카오가 응답하지 않으면"
                            + " EXTERNAL_SERVICE_UNAVAILABLE")
    @PostMapping("/auth/kakao")
    public LoginResponse login(@RequestBody @Valid LoginRequest request, HttpServletResponse http) {
        LoginResult result = authService.login(request);
        MemberAuth member = result.member();
        http.addHeader(
                HttpHeaders.SET_COOKIE,
                member == null
                        ? loginCookies.signup(result.profile().kakaoId(), result.profile().toClaims())
                        : loginCookies.login(member.id(), member.role()));
        return new LoginResponse(member == null);
    }

    @Operation(summary = "가입", description = "약관에 동의하면 부른다. 로그인한 뒤 10분 안에 부른다. AUTH_SIGNUP_EXPIRED")
    @PostMapping("/auth/signup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void signup(
            @Parameter(hidden = true) @CookieValue(name = LoginCookies.SIGNUP, required = false) @Nullable String token,
            HttpServletResponse http) {
        MemberAuth member = authService.signup(token);
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.login(member.id(), member.role()));
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.expire(LoginCookies.SIGNUP));
    }

    @Operation(summary = "로그아웃", description = "로그인이 이미 풀렸어도 204다.")
    @PostMapping("/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletResponse http) {
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.expire(LoginCookies.LOGIN));
    }
}
