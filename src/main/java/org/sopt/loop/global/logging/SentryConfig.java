package org.sopt.loop.global.logging;

import io.sentry.Breadcrumb;
import io.sentry.SentryOptions.BeforeSendCallback;
import io.sentry.protocol.SentryException;
import java.util.List;
import java.util.Objects;
import org.sopt.loop.global.error.BusinessException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class SentryConfig {
    /** 로그에서 빼는 값(쿼리, DB·외부 API 예외의 메시지)을 Sentry에도 보내지 않는다. */
    @Bean
    BeforeSendCallback hidePrivateValues() {
        return (event, hint) -> {
            if (event.getRequest() != null) {
                event.getRequest().setQueryString(null);
            }
            for (Breadcrumb breadcrumb : Objects.requireNonNullElse(event.getBreadcrumbs(), List.<Breadcrumb>of())) {
                breadcrumb.removeData("http.query");
            }
            if (SafeStackTracePrinter.isFromDbOrExternalApi(event.getThrowable())) {
                for (SentryException exception : event.getExceptions()) {
                    if (!BusinessException.class.getSimpleName().equals(exception.getType())) {
                        exception.setValue(null);
                    }
                }
            }
            return event;
        };
    }
}
