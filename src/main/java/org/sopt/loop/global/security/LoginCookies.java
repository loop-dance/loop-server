package org.sopt.loop.global.security;

import java.time.Duration;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** 쿠키 설정을 한곳에 둔다. SameSite=Lax가 다른 사이트의 위조 요청을 막으므로 None으로 바꾸지 않는다. */
@Component
@RequiredArgsConstructor
public class LoginCookies {
    public static final String LOGIN = "loop_login";
    public static final String SIGNUP = "loop_signup";

    private final LoginTokens tokens;
    private final LoginProperties properties;

    public String login(Long memberId, LoginRole role) {
        return createCookie(LOGIN, tokens.issueLogin(memberId, role), LoginTokens.Purpose.LOGIN.lifetime);
    }

    public String signup(Long kakaoId, Map<String, Object> profile) {
        return createCookie(SIGNUP, tokens.issueSignup(kakaoId, profile), LoginTokens.Purpose.SIGNUP.lifetime);
    }

    public String expire(String name) {
        return createCookie(name, "", Duration.ZERO);
    }

    private String createCookie(String name, String value, Duration lifetime) {
        return ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(properties.secureCookie())
                .sameSite("Lax")
                .path("/")
                .maxAge(lifetime)
                .build()
                .toString();
    }
}
