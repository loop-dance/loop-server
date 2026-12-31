package org.sopt.loop.domain.lesson.dto;

import java.util.List;
import org.sopt.loop.global.dto.PageParams;

public record LessonListResponse(
        List<LessonSummaryResponse> lessons, int page, int size, long totalCount, boolean hasNext) {
    public static LessonListResponse of(List<LessonSummaryResponse> lessons, PageParams pageParams, long totalCount) {
        return new LessonListResponse(
                lessons, pageParams.page(), pageParams.size(), totalCount, pageParams.hasNext(totalCount));
    }
}
