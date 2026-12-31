package org.sopt.loop.global.error;

import static java.util.stream.Collectors.joining;
import static org.springframework.web.context.request.RequestAttributes.SCOPE_REQUEST;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.logging.RequestLogFilter;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;

/** 모든 오류를 ErrorResponse 모양으로 내보내고 5xx만 error로 남긴다. Spring MVC 예외의 상태는 부모 클래스가 정한다. */
@Slf4j
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final String WRONG_FORMAT = "형식이 올바르지 않습니다";

    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(BusinessException e, WebRequest request) {
        markThrownAt(e, request);
        return respond(e, e.getErrorCode(), request);
    }

    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(AuthenticationException e, WebRequest request) {
        return respond(e, CommonErrorCode.UNAUTHENTICATED, request);
    }

    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(AccessDeniedException e, WebRequest request) {
        return respond(e, CommonErrorCode.FORBIDDEN, request);
    }

    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(RequestRejectedException e, WebRequest request) {
        return respond(e, CommonErrorCode.INVALID_REQUEST, request);
    }

    /** 깨진 % 표기(%zz). Tomcat이 쿼리를 읽다가 던진다. */
    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(InvalidParameterException e, WebRequest request) {
        return respond(e, CommonErrorCode.INVALID_REQUEST, request);
    }

    /** 확인한 뒤에 다른 요청이 먼저 저장하거나 지운 것이면 409다. 나머지는 우리가 검증이나 삭제를 빠뜨린 것이라 500이다. */
    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(DataIntegrityViolationException e, WebRequest request) {
        markThrownAt(e, request);
        if (e.getCause() instanceof ConstraintViolationException cause) {
            request.setAttribute(RequestLogFilter.CONSTRAINT, cause.getConstraintName(), SCOPE_REQUEST);
            if (cause.getKind() == ConstraintKind.UNIQUE || isReferenceDeleted(cause)) {
                return respond(e, CommonErrorCode.CONFLICT, request);
            }
        }
        return respond(e, CommonErrorCode.INTERNAL_ERROR, request);
    }

    /** 저장하려는데 참조할 데이터가 그사이 지워졌다. 지우다가 걸린 외래 키는 딸린 데이터를 빠뜨린 버그일 수 있어 뺀다. */
    private static boolean isReferenceDeleted(ConstraintViolationException e) {
        return e.getKind() == ConstraintKind.FOREIGN_KEY && !e.getSQL().startsWith("delete");
    }

    /** 둘이 동시에 고쳐 @Version이 부딪쳤거나 서로 기다리다 한쪽이 취소됐다. */
    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(ConcurrencyFailureException e, WebRequest request) {
        markThrownAt(e, request);
        return respond(e, CommonErrorCode.CONFLICT, request);
    }

    /** Swagger의 모든 API에 오류 응답 타입을 붙이는 자리이기도 하다. */
    @ApiResponse(
            responseCode = "default",
            description = "오류",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ExceptionHandler
    @Nullable ResponseEntity<Object> handle(Exception e, WebRequest request) {
        markThrownAt(e, request);
        return respond(e, CommonErrorCode.INTERNAL_ERROR, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors =
                e.getFieldErrors().stream()
                        .map(f -> new FieldError(f.getField(), f.isBindingFailure() ? WRONG_FORMAT : messageOf(f)))
                        .toList();
        return handleExceptionInternal(
                e, createBody(status, CommonErrorCode.of(status), errors), headers, status, request);
    }

    /**
     * @RequestParam과 @PathVariable에 붙인 검증.
     */
    @Override
    protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors =
                e.getParameterValidationResults().stream()
                        .flatMap(result ->
                                result.getResolvableErrors().stream()
                                        .map(error ->
                                                new FieldError(
                                                        error instanceof org.springframework.validation.FieldError f
                                                                ? f.getField()
                                                                : Objects.requireNonNullElse(
                                                                        result.getMethodParameter().getParameterName(),
                                                                        ""),
                                                        messageOf(error))))
                        .toList();
        return handleExceptionInternal(
                e, createBody(status, CommonErrorCode.of(status), errors), headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors =
                List.of(new FieldError(Objects.requireNonNullElse(e.getPropertyName(), ""), WRONG_FORMAT));
        return handleExceptionInternal(
                e, createBody(status, CommonErrorCode.of(status), errors), headers, status, request);
    }

    @Override
    protected @Nullable ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors = List.of(new FieldError(e.getParameterName(), WRONG_FORMAT));
        return handleExceptionInternal(
                e, createBody(status, CommonErrorCode.of(status), errors), headers, status, request);
    }

    private static String messageOf(MessageSourceResolvable error) {
        return Objects.requireNonNullElse(error.getDefaultMessage(), WRONG_FORMAT);
    }

    /** 본문에 형식이 틀리거나 빠진 필드가 있다. JSON이 깨져서 필드를 모르면 빈 목록이다. */
    @Override
    protected @Nullable ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldError> errors =
                e.getCause() instanceof DatabindException cause && !cause.getPath().isEmpty()
                        ? List.of(new FieldError(toFieldName(cause.getPath()), WRONG_FORMAT))
                        : List.of();
        return handleExceptionInternal(
                e, createBody(status, CommonErrorCode.of(status), errors), headers, status, request);
    }

    /** 모든 오류가 마지막에 지나는 곳. 부모 클래스가 넘기는 body(ProblemDetail)는 쓰지 않는다. */
    @Override
    protected @Nullable ResponseEntity<Object> handleExceptionInternal(
            Exception e, @Nullable Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ErrorResponse response =
                body instanceof ErrorResponse r ? r : createBody(status, CommonErrorCode.of(status), List.of());
        if (status.is5xxServerError()) {
            log.error("처리하지 못한 오류", e);
        }
        request.setAttribute(RequestLogFilter.ERROR_CODE, response.code().name(), SCOPE_REQUEST);
        var json = new HttpHeaders(headers); // 예외가 준 headers는 고칠 수 없다
        json.setContentType(MediaType.APPLICATION_JSON); // 없으면 Accept: text/html 요청의 404가 500이 된다
        return super.handleExceptionInternal(e, response, json, status, request);
    }

    private @Nullable ResponseEntity<Object> respond(Exception e, ErrorCode code, WebRequest request) {
        return handleExceptionInternal(
                e, createBody(code.getStatus(), code, List.of()), new HttpHeaders(), code.getStatus(), request);
    }

    /** 예외가 지나온 우리 코드의 첫 줄. DB에서 난 예외는 그 위가 모두 라이브러리 코드다. 모든 요청이 지나는 필터는 뺀다. */
    private static void markThrownAt(Exception e, WebRequest request) {
        Stream.of(e.getStackTrace())
                .filter(line -> line.getClassName().startsWith("org.sopt.loop") && line.getLineNumber() > 0)
                .filter(line -> !line.getClassName().endsWith("Filter"))
                .findFirst()
                .ifPresent(line ->
                        request.setAttribute(
                                RequestLogFilter.THROWN_AT,
                                line.getFileName() + ":" + line.getLineNumber(),
                                SCOPE_REQUEST));
    }

    /** 검증 오류와 같은 모양(genreIds[0])으로 적는다. */
    private static String toFieldName(List<JacksonException.Reference> path) {
        return path.stream()
                .map(part ->
                        part.getPropertyName() == null ? "[" + part.getIndex() + "]" : "." + part.getPropertyName())
                .collect(joining())
                .substring(1);
    }

    private static ErrorResponse createBody(HttpStatusCode status, ErrorCode code, List<FieldError> errors) {
        return new ErrorResponse(status.value(), code, code.getMessage(), errors);
    }
}
