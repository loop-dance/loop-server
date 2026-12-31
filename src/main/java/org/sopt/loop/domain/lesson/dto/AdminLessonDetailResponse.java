package org.sopt.loop.domain.lesson.dto;

import java.time.LocalDateTime;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.lesson.entity.Lesson;

/** 수정 화면이 채울 지금 값. version은 수정 요청에 그대로 돌려보낸다. */
public record AdminLessonDetailResponse(
        Long id,
        @Nullable Long songId,
        @Nullable Long couponId,
        List<Long> genreIds,
        List<Long> dancerIds,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        @Nullable Integer difficulty,
        @Nullable Integer price,
        @Nullable String refundPolicy,
        @Nullable String imageUrl,
        @Nullable String applyUrl,
        @Nullable String onsiteGuide,
        boolean closed,
        boolean canceled,
        long version) {

    public static AdminLessonDetailResponse of(Lesson lesson, List<Long> genreIds, List<Long> dancerIds) {
        return new AdminLessonDetailResponse(
                lesson.getId(),
                lesson.getSong() == null ? null : lesson.getSong().getId(),
                lesson.getCoupon() == null ? null : lesson.getCoupon().getId(),
                genreIds,
                dancerIds,
                lesson.getStartsAt(),
                lesson.getEndsAt(),
                lesson.getDifficulty(),
                lesson.getPrice(),
                lesson.getRefundPolicy(),
                lesson.getImageUrl(),
                lesson.getApplyUrl(),
                lesson.getOnsiteGuide(),
                lesson.isClosed(),
                lesson.isCanceled(),
                lesson.getVersion());
    }
}
