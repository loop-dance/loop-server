package org.sopt.loop.domain.lesson.repository;

import com.querydsl.core.types.dsl.BooleanExpression;
import java.time.LocalDateTime;
import org.sopt.loop.domain.lesson.entity.QLesson;

/** 여러 조회가 함께 쓰는 수업 조건. 엔티티에 같은 판단이 있으면 답이 같아야 한다. */
public final class LessonConditions {
    private LessonConditions() {}

    /** 삭제하지 않은 수업. Lesson.isDeleted의 반대다. 아래 조건에는 모두 들어 있고, 끝난 수업까지 찾는 조회는 이것을 직접 쓴다. */
    public static BooleanExpression isNotDeleted(QLesson lesson) {
        return lesson.deletedAt.isNull();
    }

    /** 삭제하지 않았고 아직 시작하지 않은 수업. Lesson.isDeleted와 Lesson.hasEnded가 모두 false다. */
    public static BooleanExpression isUpcoming(QLesson lesson, LocalDateTime now) {
        return isNotDeleted(lesson).and(lesson.startsAt.gt(now));
    }

    /** Lesson.statusAt이 OPEN인 수업. */
    public static BooleanExpression isOpen(QLesson lesson, LocalDateTime now) {
        return isUpcoming(lesson, now).and(lesson.closed.isFalse()).and(lesson.canceled.isFalse());
    }

    /** Lesson.isCouponAvailable과 같다. */
    public static BooleanExpression isCouponAvailable(QLesson lesson, LocalDateTime now) {
        return lesson.coupon.soldOut.isFalse().and(isOpen(lesson, now));
    }
}
