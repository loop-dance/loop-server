package org.sopt.loop.domain.region.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum RegionErrorCode implements ErrorCode {
    REGION_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 지역이에요.");

    private final HttpStatus status;
    private final String message;
}
