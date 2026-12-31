package org.sopt.loop.global.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.logging.RequestLogFilter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

/** 틀리거나 만료된 토큰은 로그인하지 않은 것으로 본다. 빈으로 등록하면 두 번 도므로 SecurityConfig에서 만든다. */
@RequiredArgsConstructor
class LoginTokenFilter extends OncePerRequestFilter {
    private final LoginTokens tokens;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Cookie cookie = WebUtils.getCookie(request, LoginCookies.LOGIN);
        if (cookie != null) {
            tokens.readLogin(cookie.getValue())
                    .ifPresentOrElse(
                            authentication -> login(authentication, request),
                            () -> request.setAttribute(RequestLogFilter.LOGIN_COOKIE, "rejected"));
        }
        chain.doFilter(request, response);
    }

    private static void login(Authentication authentication, HttpServletRequest request) {
        SecurityContextHolder.getContext().setAuthentication(authentication);
        request.setAttribute(
                RequestLogFilter.MEMBER_ID,
                ((LoginMember) Objects.requireNonNull(authentication.getPrincipal())).memberId());
    }
}
