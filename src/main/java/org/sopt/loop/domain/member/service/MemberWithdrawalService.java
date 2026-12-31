package org.sopt.loop.domain.member.service;

import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.auth.client.KakaoClient;
import org.sopt.loop.domain.member.repository.MemberRepository;
import org.springframework.stereotype.Service;

/** 카카오를 부르므로 @Transactional을 붙이지 않는다. */
@Service
@RequiredArgsConstructor
public class MemberWithdrawalService {
    private final KakaoClient kakaoClient;
    private final MemberService memberService;
    private final MemberRepository memberRepository;

    /** 카카오를 먼저 끊는다. 뒤가 실패해도 회원이 남아 있어 다시 탈퇴할 수 있다. */
    public void withdraw(Long memberId) {
        memberRepository
                .findById(memberId)
                .ifPresent(member -> {
                    kakaoClient.unlink(member.getKakaoId());
                    memberService.deleteMember(memberId);
                });
    }
}
