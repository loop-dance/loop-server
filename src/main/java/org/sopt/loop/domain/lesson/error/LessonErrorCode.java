package org.sopt.loop.domain.lesson.error;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.global.error.ErrorCode;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum LessonErrorCode implements ErrorCode {
    LESSON_TIME_INVALID(HttpStatus.BAD_REQUEST, "끝나는 시각은 시작 시각보다 늦어야 해요."),
    LESSON_COUPON_INVALID(HttpStatus.BAD_REQUEST, "수업을 여는 학원의 쿠폰만 고를 수 있어요."),
    LESSON_APPLY_METHOD_REQUIRED(HttpStatus.BAD_REQUEST, "신청 주소와 현장 접수 방법 중 하나는 적어야 해요."),
    LESSON_PRICE_RANGE_INVALID(HttpStatus.BAD_REQUEST, "최소 가격은 최대 가격보다 클 수 없어요."),
    LESSON_NOT_FOUND(HttpStatus.NOT_FOUND, "없는 수업이에요."),
    LESSON_ENDED(HttpStatus.CONFLICT, "신청이 종료된 수업이에요."),
    LESSON_CANCELED(HttpStatus.CONFLICT, "휴강된 수업이에요."),
    LESSON_CLOSED(HttpStatus.CONFLICT, "마감된 수업이에요.");

    private final HttpStatus status;
    private final String message;
}
