package org.sopt.loop.domain.auth.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.member.dto.MemberAuth;

/** member가 null이면 처음 온 사람이다. */
public record LoginResult(KakaoProfile profile, @Nullable MemberAuth member) {}
