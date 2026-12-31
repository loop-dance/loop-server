package org.sopt.loop.domain.lesson.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.dancer.dto.DancerResponse;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.dto.GenreResponse;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonStatus;
import org.sopt.loop.domain.song.dto.SongResponse;
import org.sopt.loop.domain.studio.dto.StudioResponse;

/** 수업 카드 하나. 수업 목록과 찜 목록이 함께 쓴다. */
public record LessonSummaryResponse(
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
        @Nullable String imageUrl,
        boolean couponAvailable,
        boolean wished) {
    public static LessonSummaryResponse of(
            Lesson lesson, List<Genre> genres, List<Dancer> dancers, boolean wished, LocalDateTime now) {
        return new LessonSummaryResponse(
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
                lesson.getImageUrl(),
                lesson.isCouponAvailable(now),
                wished);
    }
}
