package org.sopt.loop.domain.member.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.member.dto.MemberResponse;
import org.sopt.loop.domain.member.service.MemberService;
import org.sopt.loop.domain.member.service.MemberWithdrawalService;
import org.sopt.loop.global.security.LoginCookies;
import org.sopt.loop.global.security.LoginMember;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Member", description = "회원")
@RestController
@RequiredArgsConstructor
public class MemberController {
    private final MemberService memberService;
    private final MemberWithdrawalService memberWithdrawalService;
    private final LoginCookies loginCookies;

    @Operation(summary = "내 정보", description = "웹을 열 때 한 번 부른다. 로그인하지 않았으면 401이다. 부를 때마다 로그인이 다시 30일로 늘어난다.")
    @GetMapping("/members/me")
    public MemberResponse getMember(@AuthenticationPrincipal LoginMember member, HttpServletResponse http) {
        MemberResponse response = memberService.getMember(member.memberId());
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.login(member.memberId(), response.role()));
        return response;
    }

    @Operation(
            summary = "회원 탈퇴",
            description = "카카오 연결을 끊고 계정과 찜을 모두 지운다. 카카오가 응답하지 않으면 EXTERNAL_SERVICE_UNAVAILABLE이고 아무것도 지우지 않는다")
    @DeleteMapping("/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void withdraw(@AuthenticationPrincipal LoginMember member, HttpServletResponse http) {
        memberWithdrawalService.withdraw(member.memberId());
        http.addHeader(HttpHeaders.SET_COOKIE, loginCookies.expire(LoginCookies.LOGIN));
    }
}
