package org.sopt.loop.domain.lesson.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.lesson.dto.LessonCheckedAtResponse;
import org.sopt.loop.domain.lesson.dto.LessonDetailResponse;
import org.sopt.loop.domain.lesson.dto.LessonListResponse;
import org.sopt.loop.domain.lesson.dto.SearchLessonRequest;
import org.sopt.loop.domain.lesson.service.LessonService;
import org.sopt.loop.global.dto.PageParams;
import org.sopt.loop.global.security.LoginMember;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Lesson", description = "수업")
@RestController
@RequiredArgsConstructor
public class LessonController {
    private final LessonService lessonService;

    @Operation(
            summary = "수업 목록",
            description = "끝났거나 삭제한 수업은 빼고 마감과 휴강은 넣는다. page는 0부터다. 최소 가격이 최대 가격보다 크면 LESSON_PRICE_RANGE_INVALID")
    @GetMapping("/lessons")
    public LessonListResponse getLessons(
            @AuthenticationPrincipal @Nullable LoginMember member,
            @Valid @ParameterObject @ModelAttribute SearchLessonRequest request,
            @Valid @ParameterObject PageParams pageParams) {
        return lessonService.getLessons(LoginMember.toMemberId(member), request, pageParams);
    }

    @Operation(summary = "수업 상세", description = "마감, 휴강, 끝난 수업도 준다. 없거나 삭제한 수업은 LESSON_NOT_FOUND")
    @GetMapping("/lessons/{lessonId}")
    public LessonDetailResponse getLesson(
            @AuthenticationPrincipal @Nullable LoginMember member, @PathVariable Long lessonId) {
        return lessonService.getLesson(LoginMember.toMemberId(member), lessonId);
    }

    @Operation(summary = "마지막 확인 시각", description = "운영자가 수업 정보를 마지막으로 확인한 시각이다. 수업이 하나도 없으면 null이다.")
    @GetMapping("/lessons/checked-at")
    public LessonCheckedAtResponse getCheckedAt() {
        return lessonService.getCheckedAt();
    }
}
