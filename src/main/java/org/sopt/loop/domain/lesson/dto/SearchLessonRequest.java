package org.sopt.loop.domain.lesson.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.lesson.entity.LessonSort;
import org.sopt.loop.domain.lesson.entity.LessonTimeSlot;
import org.sopt.loop.global.dto.SearchText;

/** 검색어는 띄어쓰기를 지우고 소문자로 바꿔 담고, 오지 않은 값에는 기본값을 넣는다. @Nullable인 값이 null이면 그 조건으로 거르지 않는다. */
public record SearchLessonRequest(
        @Nullable @Size(max = 50) String keyword,
        @Nullable LocalDate date,
        List<@NotNull Long> genreIds,
        @Nullable Long regionId,
        @Nullable LessonTimeSlot timeSlot,
        @Nullable @Min(1) @Max(5) Integer difficulty,
        @Nullable @Min(0) Integer minPrice,
        @Nullable @Min(0) Integer maxPrice,
        Boolean openOnly,
        Boolean couponOnly,
        LessonSort sort) {
    public SearchLessonRequest {
        keyword = SearchText.normalize(keyword);
        genreIds = Objects.requireNonNullElse(genreIds, List.of());
        openOnly = Objects.requireNonNullElse(openOnly, false);
        couponOnly = Objects.requireNonNullElse(couponOnly, false);
        sort = Objects.requireNonNullElse(sort, LessonSort.EARLIEST);
    }
}
