package org.sopt.loop.domain.lesson.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.lesson.dto.AdminLessonDetailResponse;
import org.sopt.loop.domain.lesson.dto.CreateLessonRequest;
import org.sopt.loop.domain.lesson.dto.CreateLessonResponse;
import org.sopt.loop.domain.lesson.dto.UpdateLessonRequest;
import org.sopt.loop.domain.lesson.service.AdminLessonService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AdminLesson", description = "운영자 수업 관리")
@RestController
@RequiredArgsConstructor
public class AdminLessonController {
    private final AdminLessonService adminLessonService;

    @Operation(summary = "수정할 수업 조회", description = "version은 수정 요청에 그대로 보낸다. LESSON_NOT_FOUND")
    @GetMapping("/admin/lessons/{lessonId}")
    public AdminLessonDetailResponse getAdminLesson(@PathVariable Long lessonId) {
        return adminLessonService.getAdminLesson(lessonId);
    }

    @Operation(
            summary = "수업 등록",
            description =
                    "STUDIO_NOT_FOUND, SONG_NOT_FOUND, COUPON_NOT_FOUND, GENRE_NOT_FOUND, DANCER_NOT_FOUND, 다른 학원의 쿠폰은"
                            + " LESSON_COUPON_INVALID, 끝이 시작보다 늦지 않으면 LESSON_TIME_INVALID, 신청 방법이 하나도 없으면"
                            + " LESSON_APPLY_METHOD_REQUIRED")
    @PostMapping("/admin/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateLessonResponse createLesson(@RequestBody @Valid CreateLessonRequest request) {
        return adminLessonService.createLesson(request);
    }

    @Operation(
            summary = "수업 수정",
            description =
                    "바뀐 것이 없어도 보내면 확인 시각이 바뀐다. 비어 있던 곡을 넣으면 곡 공개로 기록한다. LESSON_NOT_FOUND, SONG_NOT_FOUND,"
                        + " COUPON_NOT_FOUND, GENRE_NOT_FOUND, DANCER_NOT_FOUND, 다른 학원의 쿠폰은 LESSON_COUPON_INVALID, 끝이"
                        + " 시작보다 늦지 않으면 LESSON_TIME_INVALID, 신청 방법이 하나도 없으면 LESSON_APPLY_METHOD_REQUIRED, 화면을 연 뒤 다른"
                        + " 사람이 먼저 고쳤으면 CONFLICT")
    @PutMapping("/admin/lessons/{lessonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateLesson(@PathVariable Long lessonId, @RequestBody @Valid UpdateLessonRequest request) {
        adminLessonService.updateLesson(lessonId, request);
    }

    @Operation(
            summary = "수업 삭제",
            description =
                    "찜한 회원의 찜 목록에는 status가 DELETED로 남는다. 없거나 이미 삭제한 수업은 LESSON_NOT_FOUND, 동시에 다른 사람이 고치거나 삭제했으면"
                            + " CONFLICT")
    @DeleteMapping("/admin/lessons/{lessonId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long lessonId) {
        adminLessonService.deleteLesson(lessonId);
    }
}
