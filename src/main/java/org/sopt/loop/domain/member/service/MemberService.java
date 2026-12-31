package org.sopt.loop.domain.member.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.member.dto.MemberAuth;
import org.sopt.loop.domain.member.dto.MemberResponse;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.domain.member.repository.MemberRepository;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final Clock clock;

    public MemberResponse getMember(Long memberId) {
        return memberRepository
                .findById(memberId)
                .map(MemberResponse::from)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHENTICATED));
    }

    /** 비어 있으면 아직 가입하지 않은 사람이다. */
    public Optional<MemberAuth> updateProfile(Long kakaoId, String nickname, @Nullable String profileImageUrl) {
        Optional<Member> member = memberRepository.findByKakaoId(kakaoId);
        member.ifPresent(m -> m.changeProfile(nickname, profileImageUrl));
        return member.map(MemberAuth::from);
    }

    /** 가입 버튼을 두 번 누르면 이미 있는 회원을 돌려준다. */
    public MemberAuth createMember(Long kakaoId, String nickname, @Nullable String profileImageUrl) {
        Optional<Member> joined = memberRepository.findByKakaoId(kakaoId);
        if (joined.isPresent()) {
            return MemberAuth.from(joined.get());
        }
        Member member =
                memberRepository.save(Member.create(kakaoId, nickname, profileImageUrl, LocalDateTime.now(clock)));
        return MemberAuth.from(member);
    }

    /** 찜처럼 회원에게 딸린 데이터는 외래 키의 on delete cascade로 함께 지워진다. */
    public void deleteMember(Long memberId) {
        memberRepository.deleteById(memberId);
    }
}
