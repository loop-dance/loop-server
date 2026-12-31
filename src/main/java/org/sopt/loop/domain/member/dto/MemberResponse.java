package org.sopt.loop.domain.member.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.global.security.LoginRole;

public record MemberResponse(String nickname, @Nullable String profileImageUrl, LoginRole role) {
    public static MemberResponse from(Member member) {
        return new MemberResponse(member.getNickname(), member.getProfileImageUrl(), member.getRole());
    }
}
