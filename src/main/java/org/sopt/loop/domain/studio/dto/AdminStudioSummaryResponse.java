package org.sopt.loop.domain.studio.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.region.dto.RegionResponse;
import org.sopt.loop.domain.studio.entity.Studio;

/** 운영자용 학원 목록의 한 줄. */
public record AdminStudioSummaryResponse(Long id, String name, RegionResponse region, @Nullable String address) {
    public static AdminStudioSummaryResponse from(Studio studio) {
        return new AdminStudioSummaryResponse(
                studio.getId(), studio.getName(), RegionResponse.from(studio.getRegion()), studio.getAddress());
    }
}
