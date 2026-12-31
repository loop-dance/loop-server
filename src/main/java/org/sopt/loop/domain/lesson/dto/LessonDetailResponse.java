package org.sopt.loop.domain.lesson.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.coupon.dto.CouponResponse;
import org.sopt.loop.domain.dancer.dto.DancerResponse;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.dto.GenreResponse;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonStatus;
import org.sopt.loop.domain.song.dto.SongResponse;
import org.sopt.loop.domain.studio.dto.StudioResponse;

public record LessonDetailResponse(
        Long id,
        LessonStatus status,
        boolean substituted,
        boolean rescheduled,
        List<GenreResponse> genres,
        @Nullable Integer difficulty,
        @Nullable SongResponse song,
        List<DancerResponse> dancers,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        @Nullable String previousDancerNames,
        @Nullable LocalDateTime previousStartsAt,
        @Nullable LocalDateTime previousEndsAt,
        StudioResponse studio,
        @Nullable Integer price,
        @Nullable String refundPolicy,
        @Nullable String imageUrl,
        @Nullable String applyUrl,
        @Nullable String onsiteGuide,
        @Nullable CouponResponse coupon,
        LocalDateTime checkedAt,
        boolean wished) {
    public static LessonDetailResponse of(
            Lesson lesson, List<Genre> genres, List<Dancer> dancers, boolean wished, LocalDateTime now) {
        return new LessonDetailResponse(
                lesson.getId(),
                lesson.statusAt(now),
                lesson.isSubstituted(now),
                lesson.isRescheduled(now),
                genres.stream().map(GenreResponse::from).toList(),
                lesson.getDifficulty(),
                lesson.getSong() == null ? null : SongResponse.from(lesson.getSong()),
                dancers.stream().map(DancerResponse::from).toList(),
                lesson.getStartsAt(),
                lesson.getEndsAt(),
                lesson.getPreviousDancerNames(),
                lesson.getPreviousStartsAt(),
                lesson.getPreviousEndsAt(),
                StudioResponse.from(lesson.getStudio()),
                lesson.getPrice(),
                lesson.getRefundPolicy(),
                lesson.getImageUrl(),
                lesson.getApplyUrl(),
                lesson.getOnsiteGuide(),
                lesson.getCoupon() == null ? null : CouponResponse.from(lesson.getCoupon()),
                lesson.getCheckedAt(),
                wished);
    }
}
