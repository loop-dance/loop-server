package org.sopt.loop.global.config;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.LoopApplication;
import org.sopt.loop.global.dto.DataResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpResponse;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/** 우리 Controller가 돌려준 값을 { status, data }로 감싼다. status는 실제 상태 코드를 읽어 넣어 서로 어긋나지 않는다. 오류와 Swagger, 상태 확인은 감싸지 않는다. */
@RestControllerAdvice
class DataResponseAdvice implements ResponseBodyAdvice<Object> {
    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        Class<?> controller = returnType.getContainingClass();
        return controller.isAnnotationPresent(RestController.class)
                && controller.getName().startsWith(LoopApplication.class.getPackageName())
                && returnType.getParameterType() != void.class;
    }

    @Override
    public @Nullable Object beforeBodyWrite(
            @Nullable Object body,
            MethodParameter returnType,
            MediaType contentType,
            Class<? extends HttpMessageConverter<?>> converterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (body == null) {
            return null;
        }
        int status = ((ServletServerHttpResponse) response).getServletResponse().getStatus();
        return new DataResponse(status, body);
    }
}
