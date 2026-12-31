package org.sopt.loop.domain.banner.repository;

import static org.sopt.loop.domain.banner.entity.QBanner.banner;
import static org.sopt.loop.domain.lesson.entity.QLesson.lesson;

import com.querydsl.core.types.dsl.CaseBuilder;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.banner.entity.Banner;
import org.sopt.loop.domain.banner.entity.BannerType;
import org.sopt.loop.domain.lesson.repository.LessonConditions;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BannerQueryRepository {
    private final JPAQueryFactory queryFactory;

    /** 쿠폰 배너는 그 쿠폰을 쓸 수 있는 수업이 있을 때만 보인다. */
    public List<Banner> findAllVisible(LocalDateTime now) {
        return queryFactory
                .selectFrom(banner)
                .where(
                        banner.visible.isTrue(),
                        banner.type
                                .eq(BannerType.AD)
                                .or(
                                        JPAExpressions.selectOne()
                                                .from(lesson)
                                                .where(
                                                        lesson.coupon.eq(banner.coupon),
                                                        LessonConditions.isCouponAvailable(lesson, now))
                                                .exists()))
                .orderBy(
                        new CaseBuilder().when(banner.type.eq(BannerType.COUPON)).then(0).otherwise(1).asc(),
                        banner.displayOrder.asc(),
                        banner.id.asc())
                .fetch();
    }
}
