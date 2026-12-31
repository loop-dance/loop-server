package org.sopt.loop.global.security;

import org.jspecify.annotations.Nullable;

/** 로그인한 회원. Controller에서 @AuthenticationPrincipal로 받고 Service에는 memberId만 넘긴다. */
public record LoginMember(Long memberId) {
    /** 비회원도 부르는 API에서 쓴다. 로그인하지 않았으면 null이다. */
    public static @Nullable Long toMemberId(@Nullable LoginMember member) {
        return member == null ? null : member.memberId();
    }
}
