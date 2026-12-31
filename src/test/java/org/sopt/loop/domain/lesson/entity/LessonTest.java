package org.sopt.loop.domain.lesson.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.sopt.loop.support.LessonFixture.lesson;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.lesson.error.LessonErrorCode;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;

class LessonTest {
    private static final Studio STUDIO = StudioFixture.studio(RegionFixture.region("마포구"));
    private static final LocalDateTime STARTS_AT = LocalDateTime.of(2027, 1, 20, 14, 0);
    private static final LocalDateTime ENDS_AT = STARTS_AT.plusMinutes(90);
    private static final LocalDateTime BEFORE_START = STARTS_AT.minusNanos(1000);

    @Test
    void 시작_시각이_되면_종료고_상태가_겹치면_삭제_종료_휴강_마감_순이다() {
        // given
        Lesson open = lesson(STUDIO).startsAt(STARTS_AT).create();
        Lesson closed = lesson(STUDIO).startsAt(STARTS_AT).closed().create();
        Lesson closedAndCanceled = lesson(STUDIO).startsAt(STARTS_AT).closed().canceled().create();
        Lesson deleted = lesson(STUDIO).startsAt(STARTS_AT).closed().canceled().deleted().create();

        // when & then
        assertThat(open.statusAt(BEFORE_START)).isEqualTo(LessonStatus.OPEN);
        assertThat(open.statusAt(STARTS_AT)).isEqualTo(LessonStatus.ENDED);
        assertThat(closed.statusAt(BEFORE_START)).isEqualTo(LessonStatus.CLOSED);
        assertThat(closed.statusAt(STARTS_AT)).isEqualTo(LessonStatus.ENDED);
        assertThat(closedAndCanceled.statusAt(BEFORE_START)).isEqualTo(LessonStatus.CANCELED);
        assertThat(closedAndCanceled.statusAt(STARTS_AT)).isEqualTo(LessonStatus.ENDED);
        assertThat(deleted.statusAt(BEFORE_START)).isEqualTo(LessonStatus.DELETED);
        assertThat(deleted.statusAt(STARTS_AT)).isEqualTo(LessonStatus.DELETED);
    }

    @Test
    void 쿠폰은_소진되지_않았고_신청할_수_있는_수업일_때만_쓸_수_있다() {
        // given
        Lesson noCoupon = lesson(STUDIO).startsAt(STARTS_AT).create();
        Lesson withCoupon = lesson(STUDIO).startsAt(STARTS_AT).coupon(CouponFixture.coupon(STUDIO)).create();
        Lesson withSoldOut = lesson(STUDIO).startsAt(STARTS_AT).coupon(CouponFixture.soldOutCoupon(STUDIO)).create();
        Lesson closed = lesson(STUDIO).startsAt(STARTS_AT).coupon(CouponFixture.coupon(STUDIO)).closed().create();

        // when & then
        assertThat(noCoupon.isCouponAvailable(BEFORE_START)).isFalse();
        assertThat(withCoupon.isCouponAvailable(BEFORE_START)).isTrue();
        assertThat(withCoupon.isCouponAvailable(STARTS_AT)).isFalse();
        assertThat(withSoldOut.isCouponAvailable(BEFORE_START)).isFalse();
        assertThat(closed.isCouponAvailable(BEFORE_START)).isFalse();
    }

    @Test
    void 시간이_두_번_바뀌면_바로_전_시각만_남는다() {
        // given
        Lesson lesson = lesson(STUDIO).endsAt(ENDS_AT).create();

        // when
        lesson.reschedule(ENDS_AT.plusHours(1), ENDS_AT.plusHours(2));
        lesson.reschedule(ENDS_AT.plusHours(3), ENDS_AT.plusHours(4));

        // then
        assertThat(lesson.getPreviousStartsAt()).isEqualTo(ENDS_AT.plusHours(1));
        assertThat(lesson.getPreviousEndsAt()).isEqualTo(ENDS_AT.plusHours(2));
        assertThat(lesson.isRescheduled(BEFORE_START)).isTrue();
    }

    @Test
    void 시간과_댄서를_바로_전으로_되돌리면_시간_변경도_대강도_아니다() {
        // given
        Lesson lesson = lesson(STUDIO).endsAt(ENDS_AT).create();
        LocalDateTime startsAt = lesson.getStartsAt();
        lesson.reschedule(startsAt.plusHours(1), ENDS_AT.plusHours(1));
        lesson.substitute("김하나", "박두리");

        // when
        lesson.reschedule(startsAt, ENDS_AT);
        lesson.substitute("박두리", "김하나");

        // then
        assertThat(lesson.getPreviousStartsAt()).isNull();
        assertThat(lesson.getPreviousEndsAt()).isNull();
        assertThat(lesson.getPreviousDancerNames()).isNull();
    }

    @Test
    void 시간과_댄서를_그대로_저장하면_전에_바뀐_기록이_남아_있다() {
        // given
        Lesson lesson = lesson(STUDIO).endsAt(ENDS_AT).create();
        LocalDateTime startsAt = lesson.getStartsAt();
        lesson.reschedule(startsAt.plusHours(1), ENDS_AT.plusHours(1));
        lesson.substitute("김하나", "박두리");

        // when
        lesson.reschedule(startsAt.plusHours(1), ENDS_AT.plusHours(1));
        lesson.substitute("박두리", "박두리");

        // then
        assertThat(lesson.getPreviousStartsAt()).isEqualTo(startsAt);
        assertThat(lesson.getPreviousDancerNames()).isEqualTo("김하나");
    }

    @Test
    void 마감되면_대강과_시간_변경을_표시하지_않는다() {
        // given
        Lesson lesson = lesson(STUDIO).endsAt(ENDS_AT).create();
        lesson.substitute("김하나", "박두리");
        lesson.reschedule(ENDS_AT, ENDS_AT.plusHours(1));

        // when
        lesson.changeStatus(true, false);

        // then
        assertThat(lesson.isSubstituted(BEFORE_START)).isFalse();
        assertThat(lesson.isRescheduled(BEFORE_START)).isFalse();
    }

    @Test
    void 끝나는_시각이_시작보다_늦지_않게_만들거나_바꾸면_400이다() {
        // given
        Lesson lesson = lesson(STUDIO).create();

        // when & then
        assertThatThrownBy(() -> lesson(STUDIO).time(ENDS_AT, ENDS_AT).create())
                .hasFieldOrPropertyWithValue("errorCode", LessonErrorCode.LESSON_TIME_INVALID);
        assertThatThrownBy(() -> lesson.reschedule(ENDS_AT, ENDS_AT))
                .hasFieldOrPropertyWithValue("errorCode", LessonErrorCode.LESSON_TIME_INVALID);
    }

    @Test
    void 신청_주소와_현장_접수_방법을_모두_비우면_400이다() {
        // given
        Lesson lesson = lesson(STUDIO).create();

        // when & then
        assertThatThrownBy(() -> lesson.changeApplyMethod(null, null))
                .hasFieldOrPropertyWithValue("errorCode", LessonErrorCode.LESSON_APPLY_METHOD_REQUIRED);
    }
}
