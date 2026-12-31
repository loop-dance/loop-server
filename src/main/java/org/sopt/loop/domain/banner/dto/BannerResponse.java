package org.sopt.loop.domain.banner.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.banner.entity.Banner;
import org.sopt.loop.domain.banner.entity.BannerType;

public record BannerResponse(Long id, BannerType type, String imageUrl, @Nullable String linkUrl) {

    public static BannerResponse from(Banner banner) {
        return new BannerResponse(banner.getId(), banner.getType(), banner.getImageUrl(), banner.getLinkUrl());
    }
}
