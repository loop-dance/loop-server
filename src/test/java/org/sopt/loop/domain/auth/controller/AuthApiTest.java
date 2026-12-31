package org.sopt.loop.domain.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import jakarta.servlet.http.Cookie;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.auth.dto.KakaoProfile;
import org.sopt.loop.domain.auth.error.AuthErrorCode;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.sopt.loop.global.security.LoginCookies;
import org.sopt.loop.global.security.LoginRole;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.MemberFixture;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AuthApiTest extends IntegrationTest {

    @Test
    void 만료된_로그인으로도_수업_목록은_비회원처럼_볼_수_있다() {
        // given
        Cookie old = login(1L);
        moveTo(NOW.plusDays(31));

        // when
        MvcTestResult response = mvc.get().uri("/lessons").cookie(old).exchange();

        // then
        assertThat(response).hasStatusOk();
    }

    @Test
    void 허용한_웹_주소에만_쿠키를_주고받게_한다() {
        // when
        MvcTestResult ours = preflight("https://web.test");
        MvcTestResult others = preflight("https://evil.test");

        // then
        assertThat(ours).headers().hasValue("Access-Control-Allow-Credentials", "true");
        assertThat(others).hasStatus(403);
    }

    @Test
    void 가입용_토큰과_로그인_토큰은_서로_바꿔_쓸_수_없다() {
        // given
        given(kakao.getProfile(any(), any())).willReturn(new KakaoProfile(7L, "처음", null));
        String signupToken = cookie(kakaoLogin(), LoginCookies.SIGNUP).getValue();
        String loginToken = login(1L).getValue();

        // when
        MvcTestResult loginWithSignup = getMe(new Cookie(LoginCookies.LOGIN, signupToken));
        MvcTestResult signupWithLogin = signup(new Cookie(LoginCookies.SIGNUP, loginToken));

        // then
        assertError(loginWithSignup, 401, "UNAUTHENTICATED");
        assertError(signupWithLogin, 400, "AUTH_SIGNUP_EXPIRED");
    }

    @Nested
    class 카카오_로그인 {
        @Test
        void 가입한_회원이면_바로_로그인되고_그_회원의_프로필만_새로워진다() {
            // given
            Member other = save(MemberFixture.member(6L));
            Member member = save(MemberFixture.member(7L));
            given(kakao.getProfile(any(), any()))
                    .willReturn(new KakaoProfile(7L, "새이름", "https://k.kakaocdn.net/a.jpg"));

            // when
            MvcTestResult response = kakaoLogin();

            // then
            assertThat(response)
                    .hasStatusOk()
                    .bodyJson()
                    .isEqualTo("{\"status\":200,\"data\":{\"signupRequired\":false}}");
            assertThat(getMe(cookie(response, LoginCookies.LOGIN))).hasStatusOk();
            assertThat(em.find(Member.class, member.getId()))
                    .extracting(Member::getNickname, Member::getProfileImageUrl)
                    .containsExactly("새이름", "https://k.kakaocdn.net/a.jpg");
            assertThat(em.find(Member.class, other.getId()).getNickname()).isEqualTo(other.getNickname());
        }

        @Test
        void 처음_온_사람은_약관에_동의해야_회원이_된다() {
            // given
            given(kakao.getProfile(any(), any()))
                    .willReturn(new KakaoProfile(7L, "처음", "https://k.kakaocdn.net/a.jpg"));

            // when
            MvcTestResult login = kakaoLogin();
            long membersBeforeSignup = countMembers();
            MvcTestResult signup = signup(cookie(login, LoginCookies.SIGNUP));

            // then
            assertThat(login).bodyJson().isEqualTo("{\"status\":200,\"data\":{\"signupRequired\":true}}");
            assertThat(cookie(login, LoginCookies.LOGIN)).isNull();
            assertThat(membersBeforeSignup).isZero();
            assertThat(signup).hasStatus(204);
            assertThat(getMe(cookie(signup, LoginCookies.LOGIN))).hasStatusOk();
            assertThat(cookie(signup, LoginCookies.SIGNUP).getMaxAge()).isZero();
            assertThat(em.createQuery("select m from Member m", Member.class).getResultList())
                    .singleElement()
                    .extracting(
                            Member::getKakaoId,
                            Member::getNickname,
                            Member::getProfileImageUrl,
                            Member::getRole,
                            Member::getTermsAgreedAt)
                    .containsExactly(7L, "처음", "https://k.kakaocdn.net/a.jpg", LoginRole.MEMBER, NOW);
        }

        @Test
        void 만료된_인가_코드면_400을_카카오가_응답하지_않으면_503을_준다() {
            // given
            given(kakao.getProfile(any(), any()))
                    .willThrow(new BusinessException(AuthErrorCode.AUTH_CODE_EXPIRED))
                    .willThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE));

            // when
            MvcTestResult expired = kakaoLogin();
            MvcTestResult noAnswer = kakaoLogin();

            // then
            assertError(expired, 400, "AUTH_CODE_EXPIRED");
            assertError(noAnswer, 503, "EXTERNAL_SERVICE_UNAVAILABLE");
        }

        @Test
        void 쿠키는_웹_코드와_다른_사이트가_쓸_수_없게_만든다() {
            // given
            save(MemberFixture.member(7L));
            given(kakao.getProfile(any(), any())).willReturn(new KakaoProfile(7L, "회원", null));

            // when
            MvcTestResult response = kakaoLogin();

            // then
            assertThat(response.getResponse().getHeader("Set-Cookie"))
                    .contains("; Path=/", "; Max-Age=2592000", "; Secure", "; HttpOnly", "; SameSite=Lax")
                    .doesNotContain("Domain");
        }
    }

    @Nested
    class 가입 {
        @Test
        void 로그인하고_10분까지는_가입되고_10분이_지나면_400을_준다() {
            // given
            given(kakao.getProfile(any(), any())).willReturn(new KakaoProfile(7L, "처음", null));
            Cookie token = cookie(kakaoLogin(), LoginCookies.SIGNUP);

            // when
            moveTo(NOW.plusMinutes(10).plusSeconds(1));
            MvcTestResult late = signup(token);
            moveTo(NOW.plusMinutes(10));
            MvcTestResult inTime = signup(token);

            // then
            assertError(late, 400, "AUTH_SIGNUP_EXPIRED");
            assertThat(inTime).hasStatus(204);
        }

        @Test
        void 가입_버튼을_두_번_눌러도_회원은_하나다() {
            // given
            given(kakao.getProfile(any(), any())).willReturn(new KakaoProfile(7L, "처음", null));
            Cookie token = cookie(kakaoLogin(), LoginCookies.SIGNUP);
            signup(token);

            // when
            MvcTestResult response = signup(token);

            // then
            assertThat(response).hasStatus(204);
            assertThat(countMembers()).isEqualTo(1);
        }

        @Test
        void 동시에_여러_번_가입해도_회원은_하나다() {
            // given
            given(kakao.getProfile(any(), any())).willReturn(new KakaoProfile(7L, "처음", null));
            Cookie token = cookie(kakaoLogin(), LoginCookies.SIGNUP);

            // when
            List<Integer> statuses = sendTogether(8, i -> signup(token));

            // then
            assertThat(statuses).contains(204);
            assertThat(countMembers()).isEqualTo(1);
        }
    }

    @Nested
    class 로그아웃 {
        @Test
        void 로그아웃하면_쿠키를_지운다() {
            // when
            MvcTestResult response = mvc.post().uri("/auth/logout").exchange();

            // then
            assertThat(response).hasStatus(204);
            assertThat(cookie(response, LoginCookies.LOGIN).getMaxAge()).isZero();
        }
    }

    @Nested
    class 카카오_없이_로그인 {
        @Test
        void 내_PC_전용_로그인을_다른_환경에서_부르면_404를_준다() {
            // when
            MvcTestResult response = mvc.post().uri("/auth/local/1/ADMIN").exchange();

            // then
            assertError(response, 404, "NOT_FOUND");
        }
    }

    private MvcTestResult preflight(String origin) {
        return mvc.options()
                .uri("/auth/kakao")
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "POST")
                .exchange();
    }

    private MvcTestResult kakaoLogin() {
        return mvc.post()
                .uri("/auth/kakao")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"code\",\"redirectUri\":\"https://web.test/login/kakao\"}")
                .exchange();
    }

    private MvcTestResult signup(Cookie token) {
        return mvc.post().uri("/auth/signup").cookie(token).exchange();
    }

    private static @Nullable Cookie cookie(MvcTestResult response, String name) {
        return response.getResponse().getCookie(name);
    }

    private long countMembers() {
        return em.createQuery("select count(m) from Member m", Long.class).getSingleResult();
    }
}
