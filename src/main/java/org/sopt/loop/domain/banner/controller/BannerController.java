package org.sopt.loop.domain.banner.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.banner.dto.BannerListResponse;
import org.sopt.loop.domain.banner.service.BannerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Banner", description = "홈 배너")
@RestController
@RequiredArgsConstructor
public class BannerController {
    private final BannerService bannerService;

    @Operation(summary = "배너 목록", description = "쿠폰 배너가 먼저다. 지금 쓸 수 없는 쿠폰의 배너는 뺀다. 쿠폰 배너의 linkUrl은 null이다.")
    @GetMapping("/banners")
    public BannerListResponse getBanners() {
        return bannerService.getBanners();
    }
}
