package org.sopt.loop.domain.auth.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.auth.client.KakaoClient;
import org.sopt.loop.domain.auth.dto.KakaoProfile;
import org.sopt.loop.domain.auth.dto.LoginRequest;
import org.sopt.loop.domain.auth.dto.LoginResult;
import org.sopt.loop.domain.auth.error.AuthErrorCode;
import org.sopt.loop.domain.member.dto.MemberAuth;
import org.sopt.loop.domain.member.service.MemberService;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.security.LoginTokens;
import org.springframework.stereotype.Service;

/** 카카오를 부르므로 @Transactional을 붙이지 않는다. */
@Service
@RequiredArgsConstructor
public class AuthService {
    private final KakaoClient kakaoClient;
    private final MemberService memberService;
    private final LoginTokens loginTokens;

    public LoginResult login(LoginRequest request) {
        KakaoProfile profile = kakaoClient.getProfile(request.code(), request.redirectUri());
        Optional<MemberAuth> member =
                memberService.updateProfile(profile.kakaoId(), profile.nickname(), profile.profileImageUrl());
        return new LoginResult(profile, member.orElse(null));
    }

    public MemberAuth signup(@Nullable String signupToken) {
        KakaoProfile profile =
                loginTokens
                        .readSignup(signupToken == null ? "" : signupToken)
                        .map(KakaoProfile::from)
                        .orElseThrow(() -> new BusinessException(AuthErrorCode.AUTH_SIGNUP_EXPIRED));
        return memberService.createMember(profile.kakaoId(), profile.nickname(), profile.profileImageUrl());
    }
}
