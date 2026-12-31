package org.sopt.loop.domain.member.dto;

import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.global.security.LoginRole;

public record MemberAuth(Long id, LoginRole role) {
    public static MemberAuth from(Member member) {
        return new MemberAuth(member.getId(), member.getRole());
    }
}
