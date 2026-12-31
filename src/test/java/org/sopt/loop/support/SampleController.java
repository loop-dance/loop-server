package org.sopt.loop.support;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.sopt.loop.global.security.LoginMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 공통 동작 테스트에서만 부르는 주소. 테스트를 돌릴 때만 뜬다. */
@RestController
class SampleController {
    private final SampleItemRepository items;

    SampleController(SampleItemRepository items) {
        this.items = items;
    }

    @GetMapping("/sample/me")
    LoginMember getSampleMember(@AuthenticationPrincipal LoginMember member) {
        return member;
    }

    @GetMapping("/admin/sample")
    LoginMember getAdminSample(@AuthenticationPrincipal LoginMember member) {
        return member;
    }

    @GetMapping("/sample/times")
    SampleTimeResponse getSampleTime() {
        return new SampleTimeResponse(LocalDateTime.of(2027, 1, 16, 19, 30, 0, 123_456_000), null);
    }

    @PostMapping("/sample/times")
    SampleTimeResponse createSampleTime(@RequestBody @Valid CreateSampleTimeRequest request) {
        return new SampleTimeResponse(request.startsAt(), request.songTitle());
    }

    @GetMapping("/sample/params")
    LocalDate getSampleParam(@RequestParam LocalDate date, @RequestParam(defaultValue = "20") @Max(100) int size) {
        return date;
    }

    @GetMapping("/sample/boom")
    void getSampleBoom() {
        throw new IllegalStateException("secret@loop.test");
    }

    @GetMapping("/sample/rejected")
    void getSampleRejected() {
        throw new BusinessException(CommonErrorCode.CONFLICT);
    }

    @PostMapping("/sample/items")
    void createSampleItem(
            @RequestParam String name,
            @RequestParam int quantity,
            @RequestParam(required = false) @Nullable Long parentId) {
        items.save(SampleItem.create(name, quantity, parentId));
    }

    @DeleteMapping("/sample/items/{id}")
    void deleteSampleItem(@PathVariable Long id) {
        items.deleteById(id);
    }

    record CreateSampleTimeRequest(
            @NotBlank String title, @NotNull LocalDateTime startsAt, @Nullable String songTitle) {}

    record SampleTimeResponse(LocalDateTime startsAt, @Nullable String songTitle) {}
}
