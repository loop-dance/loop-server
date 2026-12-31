package org.sopt.loop.support;

import java.time.LocalDateTime;
import org.sopt.loop.domain.member.entity.Member;

public class MemberFixture {
    public static Member member(Long kakaoId) {
        return Member.create(kakaoId, "회원" + kakaoId, null, LocalDateTime.of(2027, 1, 1, 9, 0));
    }
}
