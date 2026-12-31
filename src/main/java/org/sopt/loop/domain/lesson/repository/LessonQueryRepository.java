package org.sopt.loop.domain.lesson.repository;

import static org.sopt.loop.domain.coupon.entity.QCoupon.coupon;
import static org.sopt.loop.domain.genre.entity.QGenre.genre;
import static org.sopt.loop.domain.lesson.entity.QLesson.lesson;
import static org.sopt.loop.domain.lesson.entity.QLessonDancer.lessonDancer;
import static org.sopt.loop.domain.lesson.entity.QLessonGenre.lessonGenre;
import static org.sopt.loop.domain.region.entity.QRegion.region;
import static org.sopt.loop.domain.song.entity.QSong.song;
import static org.sopt.loop.domain.studio.entity.QStudio.studio;

import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.lesson.dto.SearchLessonRequest;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonSort;
import org.sopt.loop.domain.lesson.entity.LessonTimeSlot;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LessonQueryRepository {
    private final JPAQueryFactory queryFactory;

    /** genreIds는 요청의 장르에서 Service가 상위 장르를 뺀 것이다. */
    public List<Lesson> findAllByRequest(
            SearchLessonRequest request, List<Long> genreIds, LocalDateTime now, Pageable pageable) {
        return queryFactory
                .selectFrom(lesson)
                .join(lesson.studio, studio)
                .fetchJoin()
                .join(studio.region, region)
                .fetchJoin()
                .leftJoin(lesson.song, song)
                .fetchJoin()
                .leftJoin(lesson.coupon, coupon)
                .fetchJoin()
                .where(matches(request, genreIds, now))
                .orderBy(toOrder(request.sort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
    }

    public long countByRequest(SearchLessonRequest request, List<Long> genreIds, LocalDateTime now) {
        Long count = queryFactory.select(lesson.count()).from(lesson).where(matches(request, genreIds, now)).fetchOne();
        return Objects.requireNonNull(count);
    }

    /** null인 조건은 QueryDSL이 뺀다. */
    private static BooleanExpression[] matches(SearchLessonRequest request, List<Long> genreIds, LocalDateTime now) {
        return new BooleanExpression[] {
            LessonConditions.isUpcoming(lesson, now),
            containsKeyword(request.keyword()),
            startsOn(request.date()),
            hasGenre(genreIds),
            isInRegion(request.regionId()),
            startsWithin(request.timeSlot()),
            request.difficulty() == null ? null : lesson.difficulty.eq(request.difficulty()),
            request.minPrice() == null ? null : lesson.price.goe(request.minPrice()),
            request.maxPrice() == null ? null : lesson.price.loe(request.maxPrice()),
            request.openOnly() ? LessonConditions.isOpen(lesson, now) : null,
            request.couponOnly() ? lesson.coupon.isNotNull() : null
        };
    }

    private static @Nullable BooleanExpression containsKeyword(@Nullable String keyword) {
        if (keyword == null) {
            return null;
        }
        return lesson.song
                .id
                .in(JPAExpressions.select(song.id).from(song).where(song.searchText.contains(keyword)))
                .or(
                        lesson.id.in(
                                JPAExpressions.select(lessonDancer.lesson.id)
                                        .from(lessonDancer)
                                        .where(lessonDancer.dancer.searchText.contains(keyword))));
    }

    private static @Nullable BooleanExpression startsOn(@Nullable LocalDate date) {
        if (date == null) {
            return null;
        }
        return lesson.startsAt.goe(date.atStartOfDay()).and(lesson.startsAt.lt(date.plusDays(1).atStartOfDay()));
    }

    private static @Nullable BooleanExpression hasGenre(List<Long> genreIds) {
        if (genreIds.isEmpty()) {
            return null;
        }
        return lesson.id.in(
                JPAExpressions.select(lessonGenre.lesson.id)
                        .from(lessonGenre)
                        .join(lessonGenre.genre, genre)
                        .where(genre.id.in(genreIds).or(genre.parent.id.in(genreIds))));
    }

    private static @Nullable BooleanExpression isInRegion(@Nullable Long regionId) {
        if (regionId == null) {
            return null;
        }
        return lesson.studio.id.in(
                JPAExpressions.select(studio.id)
                        .from(studio)
                        .join(studio.region, region)
                        .where(region.id.eq(regionId).or(region.parent.id.eq(regionId))));
    }

    private static @Nullable BooleanExpression startsWithin(@Nullable LessonTimeSlot timeSlot) {
        if (timeSlot == null) {
            return null;
        }
        return lesson.startsAt.hour().goe(timeSlot.getFromHour()).and(lesson.startsAt.hour().lt(timeSlot.getToHour()));
    }

    private static OrderSpecifier<?>[] toOrder(LessonSort sort) {
        return switch (sort) {
            case EARLIEST -> new OrderSpecifier<?>[] {lesson.startsAt.asc(), lesson.id.asc()};
            case LOWEST_PRICE ->
                    new OrderSpecifier<?>[] {lesson.price.asc().nullsLast(), lesson.startsAt.asc(), lesson.id.asc()};
        };
    }
}
