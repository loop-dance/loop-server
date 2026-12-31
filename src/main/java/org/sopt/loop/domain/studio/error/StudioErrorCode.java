package org.sopt.loop.domain.studio.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum StudioErrorCode implements ErrorCode {
    STUDIO_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 학원이에요."),
    STUDIO_ALREADY_EXISTS(HttpStatus.CONFLICT, "같은 이름의 학원이 이미 있어요."),
    STUDIO_IN_USE(HttpStatus.CONFLICT, "수업이나 쿠폰이 있는 학원은 지울 수 없어요.");

    private final HttpStatus status;
    private final String message;
}
