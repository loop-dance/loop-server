package org.sopt.loop.domain.studio.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.studio.entity.Studio;

/** 수정 화면이 채울 지금 값. version은 수정 요청에 그대로 돌려보낸다. */
public record AdminStudioDetailResponse(
        Long id,
        Long regionId,
        String name,
        @Nullable String address,
        @Nullable String instagramUrl,
        @Nullable String logoUrl,
        long version) {

    public static AdminStudioDetailResponse from(Studio studio) {
        return new AdminStudioDetailResponse(
                studio.getId(),
                studio.getRegion().getId(),
                studio.getName(),
                studio.getAddress(),
                studio.getInstagramUrl(),
                studio.getLogoUrl(),
                studio.getVersion());
    }
}
