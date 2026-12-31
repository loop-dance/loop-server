package org.sopt.loop.global.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.boot.logging.StandardStackTracePrinter;
import org.springframework.web.client.RestClientException;

class SafeStackTracePrinterTest {
    private final SafeStackTracePrinter printer = new SafeStackTracePrinter(StandardStackTracePrinter.rootLast());

    @Test
    void 외부_API_예외의_메시지는_빼고_우리가_적은_설명은_남긴다() {
        // given
        var cause = new RestClientException("400: {access_token: SECRET}");
        var exception = new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE, "kakao 400 KOE010", cause);

        // when
        String printed = printer.printStackTraceToString(exception);

        // then
        assertThat(printed).contains("EXTERNAL_SERVICE_UNAVAILABLE: kakao 400 KOE010").doesNotContain("SECRET");
    }

    @Test
    void 예외가_난_곳과_우리_코드의_줄만_남긴다() {
        // when
        String printed = printer.printStackTraceToString(new IllegalStateException());

        // then
        assertThat(printed).contains("SafeStackTracePrinterTest.java").doesNotContain("org.junit", "java.base");
    }
}
