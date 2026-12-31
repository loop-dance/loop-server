package org.sopt.loop.global.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** 요청마다 번호를 붙이고, 끝나면 한 줄을 남긴다. Security보다 바깥에 있어야 401과 403도 남는다. */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class RequestLogFilter extends OncePerRequestFilter {
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    // 다른 클래스가 요청에 붙여 두면 요청 로그에 함께 남는 값
    public static final String ERROR_CODE = "code";
    public static final String THROWN_AT = "thrownAt";
    public static final String CONSTRAINT = "constraint";
    public static final String MEMBER_ID = "memberId";

    /** 쿠키가 왔지만 만료됐거나 서명이 틀리면 rejected. 401인데 이것도 memberId도 없으면 쿠키가 오지 않은 것이다. */
    public static final String LOGIN_COOKIE = "loginCookie";

    /** 이 요청이 실행한 SQL의 수. */
    public static final String QUERIES = "queries";

    // 같은 타입의 빈이 둘이라 필드 이름이 빈 이름과 같아야 한다
    private final HandlerExceptionResolver handlerExceptionResolver;
    private final QueryCounter queryCounter;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) {
        long start = System.nanoTime();
        String id = UUID.randomUUID().toString();
        response.setHeader(REQUEST_ID_HEADER, id);
        queryCounter.reset();
        try (MDC.MDCCloseable _ = MDC.putCloseable("requestId", id)) {
            try {
                chain.doFilter(request, response);
            } catch (Exception e) {
                // 필터에서 난 예외도 GlobalExceptionHandler로 보내야 번호가 붙은 로그와 같은 모양의 응답이 나간다
                handlerExceptionResolver.resolveException(request, response, null, e);
            }
            request.setAttribute(QUERIES, queryCounter.reset());
            // ? 뒤에는 검색어나 인가 코드가 올 수 있어 남기지 않는다
            if (!request.getRequestURI().startsWith("/actuator/health")) {
                LoggingEventBuilder line =
                        log.atInfo()
                                .addKeyValue("method", request.getMethod())
                                .addKeyValue("path", request.getRequestURI())
                                .addKeyValue("status", response.getStatus())
                                .addKeyValue("ms", (System.nanoTime() - start) / 1_000_000);
                for (String name : List.of(QUERIES, ERROR_CODE, THROWN_AT, CONSTRAINT, LOGIN_COOKIE, MEMBER_ID)) {
                    if (request.getAttribute(name) != null) {
                        line = line.addKeyValue(name, request.getAttribute(name));
                    }
                }
                line.log("요청 끝");
            }
        }
    }
}
