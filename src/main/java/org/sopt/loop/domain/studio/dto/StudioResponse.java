package org.sopt.loop.domain.studio.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.region.dto.RegionResponse;
import org.sopt.loop.domain.studio.entity.Studio;

public record StudioResponse(
        Long id,
        String name,
        RegionResponse region,
        @Nullable String address,
        @Nullable String instagramUrl,
        @Nullable String logoUrl) {
    public static StudioResponse from(Studio studio) {
        return new StudioResponse(
                studio.getId(),
                studio.getName(),
                RegionResponse.from(studio.getRegion()),
                studio.getAddress(),
                studio.getInstagramUrl(),
                studio.getLogoUrl());
    }
}
