package org.sopt.loop.domain.lesson.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.domain.lesson.entity.QLesson.lesson;
import static org.sopt.loop.support.LessonFixture.lesson;

import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonStatus;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.LessonFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.beans.factory.annotation.Autowired;

class LessonConditionsTest extends IntegrationTest {
    @Autowired JPAQueryFactory queryFactory;

    @Test
    void 조회_조건과_엔티티의_판단은_모든_상태에서_같다() {
        // given
        Studio studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
        var coupon = save(CouponFixture.coupon(studio));
        var soldOut = save(CouponFixture.soldOutCoupon(studio));
        List<Lesson> lessons = new ArrayList<>();
        for (var startsAt : List.of(NOW.minusMinutes(30), NOW, NOW.plusSeconds(1))) {
            for (boolean closed : List.of(false, true)) {
                for (boolean canceled : List.of(false, true)) {
                    for (boolean deleted : List.of(false, true)) {
                        for (var used : Arrays.asList(null, coupon, soldOut)) {
                            LessonFixture fixture = lesson(studio).startsAt(startsAt).coupon(used);
                            if (closed) fixture.closed();
                            if (canceled) fixture.canceled();
                            if (deleted) fixture.deleted();
                            lessons.add(save(fixture.create()));
                        }
                    }
                }
            }
        }

        // when & then
        assertSame(lessons, LessonConditions.isNotDeleted(lesson), l -> !l.isDeleted());
        assertSame(lessons, LessonConditions.isUpcoming(lesson, NOW), l -> !l.isDeleted() && !l.hasEnded(NOW));
        assertSame(lessons, LessonConditions.isOpen(lesson, NOW), l -> l.statusAt(NOW) == LessonStatus.OPEN);
        assertSame(lessons, LessonConditions.isCouponAvailable(lesson, NOW), l -> l.isCouponAvailable(NOW));
    }

    private void assertSame(List<Lesson> lessons, BooleanExpression condition, Predicate<Lesson> judgement) {
        assertThat(queryFactory.select(lesson.id).from(lesson).where(condition).fetch())
                .containsExactlyInAnyOrderElementsOf(lessons.stream().filter(judgement).map(Lesson::getId).toList());
    }
}
