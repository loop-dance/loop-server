package org.sopt.loop.domain.region.dto;

import org.sopt.loop.domain.region.entity.Region;

public record RegionResponse(Long id, String name) {
    public static RegionResponse from(Region region) {
        return new RegionResponse(region.getId(), region.getName());
    }
}
