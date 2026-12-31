package org.sopt.loop.domain.dancer.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum DancerErrorCode implements ErrorCode {
    DANCER_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 댄서예요.");

    private final HttpStatus status;
    private final String message;
}
