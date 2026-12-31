package org.sopt.loop.domain.auth.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {
    AUTH_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "로그인하지 못했어요. 다시 시도해 주세요."),
    AUTH_SIGNUP_EXPIRED(HttpStatus.BAD_REQUEST, "시간이 지나 다시 로그인해야 해요.");

    private final HttpStatus status;
    private final String message;
}
