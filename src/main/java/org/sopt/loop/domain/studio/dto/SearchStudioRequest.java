package org.sopt.loop.domain.studio.dto;

import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.global.dto.SearchText;

/** 검색어는 띄어쓰기를 지우고 소문자로 바꿔 담는다. null이면 모든 학원을 찾는다. */
public record SearchStudioRequest(@Nullable @Size(max = 50) String keyword) {
    public SearchStudioRequest {
        keyword = SearchText.normalize(keyword);
    }
}
