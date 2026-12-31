package org.sopt.loop.domain.studio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** 로고는 https만, 인스타그램 주소는 http도 받는다. */
public record CreateStudioRequest(
        @NotNull Long regionId,
        @NotBlank @Size(max = 100) String name,
        @Nullable @Size(max = 200) String address,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https?://.+") String instagramUrl,
        @Nullable @Size(max = 2000) @Pattern(regexp = "https://.+") String logoUrl) {}
