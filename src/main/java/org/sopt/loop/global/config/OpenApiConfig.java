package org.sopt.loop.global.config;

import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.media.JsonSchema;
import io.swagger.v3.oas.models.media.Schema;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.sopt.loop.LoopApplication;
import org.sopt.loop.global.error.ErrorCode;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.util.Assert;
import org.springframework.util.ClassUtils;

/** 웹이 Swagger에서 만드는 TypeScript 타입을 실제 응답과 맞춘다. */
@Configuration
class OpenApiConfig {

    static {
        // enum을 필드마다 펼치지 않고 이름 있는 타입 하나로 내보낸다.
        ModelResolver.enumsAsRef = true;
    }

    /** 응답(이름이 Request로 끝나지 않는 것)의 필드는 항상 나가므로 모두 필수로 표시한다. null이 될 수 있는지는 @Nullable로 정해진다. */
    @Bean
    OpenApiCustomizer requiredResponseFields() {
        return openApi -> {
            openApi.getComponents()
                    .getSchemas()
                    .forEach((name, schema) -> {
                        if (schema.getProperties() != null && !name.endsWith("Request")) {
                            schema.setRequired(List.copyOf(schema.getProperties().keySet()));
                        }
                    });
        };
    }

    /** 응답을 DataResponseAdvice가 감싸는 모양과 맞춘다. 본문이 없는 204와 오류(default)는 그대로 둔다. */
    @Bean
    OperationCustomizer wrappedResponses() {
        return (operation, handlerMethod) -> {
            operation
                    .getResponses()
                    .forEach((status, response) -> {
                        if (status.startsWith("2") && response.getContent() != null) {
                            response.getContent()
                                    .values()
                                    .forEach(content -> content.setSchema(wrap(content.getSchema())));
                        }
                    });
            return operation;
        };
    }

    private static Schema<?> wrap(Schema<?> data) {
        var status = new JsonSchema();
        status.addType("integer");
        status.setFormat("int32");
        var wrapped = new JsonSchema();
        wrapped.addType("object");
        wrapped.addProperty("status", status);
        wrapped.addProperty("data", data);
        wrapped.setRequired(List.of("status", "data"));
        return wrapped;
    }

    /** ErrorCode를 구현한 enum을 모두 찾아 오류 코드를 문자열 유니언 하나로 내보낸다. 이름이 겹치면 앱이 시작되지 않는다. */
    @Bean
    OpenApiCustomizer errorCodeUnion() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));
        List<String> names =
                scanner.findCandidateComponents(LoopApplication.class.getPackageName()).stream()
                        .map(bean -> ClassUtils.resolveClassName(Objects.requireNonNull(bean.getBeanClassName()), null))
                        .filter(Class::isEnum)
                        .flatMap(type -> Arrays.stream(type.getEnumConstants()))
                        .map(code -> ((ErrorCode) code).name())
                        .sorted()
                        .toList();
        Assert.state(names.size() == Set.copyOf(names).size(), () -> "오류 코드 이름이 겹칩니다: " + names);
        var schema = new JsonSchema();
        schema.addType("string");
        schema.setEnum(List.copyOf(names));
        return openApi -> openApi.getComponents().addSchemas("ErrorCode", schema);
    }

    /** 어디에서도 쓰지 않는 타입을 빼고, enum 타입에서 null을 뺀다. null이 될 수 있는 응답 필드는 필드 쪽에 따로 표시된다. */
    @Bean
    OpenApiCustomizer cleanSchemas() {
        return openApi -> {
            var schemas = openApi.getComponents().getSchemas();
            schemas.remove("HttpStatus");
            schemas.values()
                    .forEach(schema -> {
                        if (schema.getEnum() != null && schema.getTypes() != null) {
                            schema.getTypes().remove("null");
                        }
                    });
        };
    }

    /** 쿼리 값에 null을 넣으면 "null"이라는 글자로 전송되므로, 쿼리 타입에서 null을 뺀다. */
    @Bean
    ParameterCustomizer nonNullQueryParameters() {
        return (parameter, methodParameter) -> {
            if (parameter != null && parameter.getSchema() != null && parameter.getSchema().getTypes() != null) {
                parameter.getSchema().getTypes().remove("null");
            }
            return parameter;
        };
    }
}
