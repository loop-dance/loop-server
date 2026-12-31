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

/** 화면의 값을 모두 보낸다. null이거나 빠진 값은 '안 바꿈'이 아니라 '값 없음'이다. version은 수정 화면을 열 때 받은 값이다. */
public record UpdateLessonRequest(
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
        @Nullable @Size(max = 2000) String onsiteGuide,
        @NotNull Boolean closed,
        @NotNull Boolean canceled,
        @NotNull Long version) {}
