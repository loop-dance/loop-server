package org.sopt.loop.domain.lesson.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** 신청 주소와 현장 접수 방법 중 하나는 있어야 한다. 쿠폰은 그 학원의 것이어야 한다. */
public record CreateLessonRequest(
        @NotNull Long studioId,
        @Nullable Long songId,
        @Nullable Long couponId,
        @NotEmpty List<@NotNull Long> genreIds,
        @NotEmpty List<@NotNull Long> dancerIds,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime endsAt,
        @Nullable @Min(1) @Max(5) Integer difficulty,
        @Nullable @Min(0) Integer price,
        @Nullable @Size(max = 2000) String refundPolicy,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https://.+") String imageUrl,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https?://.+") String applyUrl,
        @Nullable @Size(max = 2000) String onsiteGuide) {}
