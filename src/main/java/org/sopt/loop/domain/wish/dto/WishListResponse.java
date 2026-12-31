package org.sopt.loop.domain.wish.dto;

import java.util.List;
import org.sopt.loop.domain.lesson.dto.LessonSummaryResponse;

public record WishListResponse(List<LessonSummaryResponse> lessons) {}
