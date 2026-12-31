package org.sopt.loop.domain.lesson.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 수업이 시작하는 시(hour)로 나눈다. fromHour 이상, toHour 미만이다. */
@Getter
@RequiredArgsConstructor
public enum LessonTimeSlot {
    MORNING(0, 12),
    AFTERNOON(12, 18),
    EVENING(18, 24);

    private final int fromHour;
    private final int toHour;
}
