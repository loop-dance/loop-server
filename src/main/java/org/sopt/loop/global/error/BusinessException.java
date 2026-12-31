package org.sopt.loop.global.error;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

/** 예상한 실패. 다른 예외를 바꿔 던질 때는 원래 예외를 cause로 넘긴다. */
@Getter
public class BusinessException extends RuntimeException {
    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.name());
        this.errorCode = errorCode;
    }

    /** detail은 로그와 Sentry에 그대로 남는다. "kakao 400 KOE010"처럼 상태와 오류 코드만 적는다. */
    public BusinessException(ErrorCode errorCode, String detail, @Nullable Throwable cause) {
        super(errorCode.name() + ": " + detail, cause);
        this.errorCode = errorCode;
    }
}
