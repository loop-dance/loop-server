package org.sopt.loop.domain.studio.dto;

import java.util.List;
import org.sopt.loop.global.dto.PageParams;

public record AdminStudioListResponse(
        List<AdminStudioSummaryResponse> studios, int page, int size, long totalCount, boolean hasNext) {
    public static AdminStudioListResponse of(
            List<AdminStudioSummaryResponse> studios, PageParams pageParams, long totalCount) {
        return new AdminStudioListResponse(
                studios, pageParams.page(), pageParams.size(), totalCount, pageParams.hasNext(totalCount));
    }
}
