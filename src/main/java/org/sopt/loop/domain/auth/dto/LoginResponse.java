package org.sopt.loop.domain.auth.dto;

/** signupRequired가 true면 약관 화면을 연다. */
public record LoginResponse(boolean signupRequired) {}
