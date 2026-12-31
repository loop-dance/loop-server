package org.sopt.loop.global.logging;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Objects;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.error.BusinessException;
import org.springframework.boot.logging.StackTracePrinter;
import org.springframework.boot.logging.StandardStackTracePrinter;
import org.springframework.web.client.RestClientException;

/**
 * 서버 로그(JSON)의 예외를 짧고 안전하게 찍는다. DB·외부 API 예외의 메시지에는 저장하려던 값과 응답 본문이 그대로 들어 있어 뺀다. 줄은 예외가 난 곳과 우리 코드만 남긴다. 전부는 Sentry에
 * 있다.
 */
class SafeStackTracePrinter implements StackTracePrinter {
    private final StandardStackTracePrinter printer;

    SafeStackTracePrinter(StandardStackTracePrinter printer) {
        this.printer =
                printer.withFormatter(e -> hasPrivateMessage(e) ? e.getClass().getName() + toSqlState(e) : e.toString())
                        .withFrameFilter((i, line) -> i == 0 || line.getClassName().startsWith("org.sopt.loop"));
    }

    @Override
    public void printStackTrace(Throwable e, Appendable out) throws IOException {
        printer.printStackTrace(e, out);
    }

    static boolean isFromDbOrExternalApi(@Nullable Throwable e) {
        return Stream.iterate(e, Objects::nonNull, Throwable::getCause)
                .anyMatch(cause -> cause instanceof SQLException || cause instanceof RestClientException);
    }

    /** 감싼 예외의 메시지에도 안쪽 메시지가 복사되므로 원인까지 본다. BusinessException의 메시지는 우리가 적은 것뿐이라 남긴다. */
    private static boolean hasPrivateMessage(Throwable e) {
        return !(e instanceof BusinessException) && isFromDbOrExternalApi(e);
    }

    private static String toSqlState(Throwable e) {
        return e instanceof SQLException sql ? " (SQLState " + sql.getSQLState() + ")" : "";
    }
}
