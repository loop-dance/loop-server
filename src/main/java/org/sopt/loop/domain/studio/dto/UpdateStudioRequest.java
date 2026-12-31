package org.sopt.loop.domain.studio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** 화면의 값을 모두 보낸다. null이거나 빠진 값은 '값 없음'이다. version은 수정 화면을 열 때 받은 값이다. */
public record UpdateStudioRequest(
        @NotNull Long regionId,
        @NotBlank @Size(max = 100) String name,
        @Nullable @Size(max = 200) String address,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https?://.+") String instagramUrl,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https://.+") String logoUrl,
        @NotNull Long version) {}
