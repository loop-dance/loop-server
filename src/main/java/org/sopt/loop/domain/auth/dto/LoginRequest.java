package org.sopt.loop.domain.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(@NotBlank @Size(max = 2000) String code, @NotBlank @Size(max = 2000) String redirectUri) {}
