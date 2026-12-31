package org.sopt.loop.domain.coupon.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum CouponErrorCode implements ErrorCode {
    COUPON_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 쿠폰이에요.");

    private final HttpStatus status;
    private final String message;
}
