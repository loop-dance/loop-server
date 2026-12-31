package org.sopt.loop.domain.dancer.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.dancer.entity.Dancer;

/** 이름은 한글과 영문 중 하나가 항상 있다. */
public record DancerResponse(Long id, @Nullable String nameKo, @Nullable String nameEn, @Nullable String instagramUrl) {
    public static DancerResponse from(Dancer dancer) {
        return new DancerResponse(dancer.getId(), dancer.getNameKo(), dancer.getNameEn(), dancer.getInstagramUrl());
    }
}
