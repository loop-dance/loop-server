package org.sopt.loop.domain.wish.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.wish.dto.WishListResponse;
import org.sopt.loop.domain.wish.service.WishService;
import org.sopt.loop.global.security.LoginMember;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Wish", description = "찜")
@RestController
@RequiredArgsConstructor
public class WishController {
    private final WishService wishService;

    @Operation(summary = "찜 목록", description = "빠른 일정순이고 종료된 수업은 맨 아래에 둔다. 운영자가 삭제한 수업도 status가 DELETED로 남는다.")
    @GetMapping("/wishes")
    public WishListResponse getWishes(@AuthenticationPrincipal LoginMember member) {
        return wishService.getWishes(member.memberId());
    }

    @Operation(
            summary = "찜하기",
            description =
                    "이미 찜했으면 그대로 204. 없거나 삭제한 수업은 LESSON_NOT_FOUND, 마감된 수업은 LESSON_CLOSED, 휴강된 수업은 LESSON_CANCELED, 종료된"
                            + " 수업은 LESSON_ENDED")
    @PutMapping("/lessons/{lessonId}/wish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void createWish(@AuthenticationPrincipal LoginMember member, @PathVariable Long lessonId) {
        wishService.createWish(member.memberId(), lessonId);
    }

    @Operation(summary = "찜 해제", description = "찜하지 않은 수업이어도 204")
    @DeleteMapping("/lessons/{lessonId}/wish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWish(@AuthenticationPrincipal LoginMember member, @PathVariable Long lessonId) {
        wishService.deleteWish(member.memberId(), lessonId);
    }
}
