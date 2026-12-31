package org.sopt.loop.domain.member.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.sopt.loop.support.LessonFixture.lesson;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.domain.wish.entity.Wish;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.sopt.loop.global.security.LoginCookies;
import org.sopt.loop.global.security.LoginRole;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.MemberFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class MemberApiTest extends IntegrationTest {

    @Nested
    class 내_정보 {
        @Test
        void 내_정보는_로그인한_회원의_것만_준다() {
            // given
            save(MemberFixture.member(7L));
            Member me = save(MemberFixture.member(8L));

            // when
            MvcTestResult response = getMe(login(me.getId()));

            // then
            assertData(response, 200, "{\"nickname\":\"회원8\",\"profileImageUrl\":null,\"role\":\"MEMBER\"}");
        }

        @Test
        void 웹을_열면_로그인이_다시_30일로_늘어난다() {
            // given
            Cookie first = login(save(MemberFixture.member(7L)).getId());
            moveTo(NOW.plusDays(29));
            Cookie renewed = renewLogin(first);

            // when
            moveTo(NOW.plusDays(30));
            MvcTestResult justBefore = getMe(first);
            moveTo(NOW.plusDays(30).plusSeconds(1));
            MvcTestResult withFirst = getMe(first);
            MvcTestResult withRenewed = getMe(renewed);

            // then
            assertThat(justBefore).hasStatusOk();
            assertError(withFirst, 401, "UNAUTHENTICATED");
            assertThat(withRenewed).hasStatusOk();
        }

        @Test
        void 로그인이_프로필을_저장해도_그사이_바뀐_역할은_그대로다() {
            // given
            Member member = save(MemberFixture.member(7L));

            // when
            tx.executeWithoutResult(s -> {
                Member loggingIn = em.find(Member.class, member.getId());
                jdbc.update("update members set role = 'ADMIN' where id = ?", member.getId());
                loggingIn.changeProfile("새 이름", null);
            });

            // then
            Member saved = em.find(Member.class, member.getId());
            assertThat(saved.getNickname()).isEqualTo("새 이름");
            assertThat(saved.getRole()).isEqualTo(LoginRole.ADMIN);
        }

        @Test
        void 탈퇴한_회원의_로그인으로_웹을_열면_401이고_쿠키를_새로_주지_않는다() {
            // when
            MvcTestResult response = getMe(login(999999L));

            // then
            assertError(response, 401, "UNAUTHENTICATED");
            assertThat(response).doesNotContainHeader("Set-Cookie");
        }
    }

    @Nested
    class 회원_탈퇴 {
        @Test
        void 탈퇴하면_카카오_연결을_끊고_쿠키를_지운다() {
            // given
            Member me = save(MemberFixture.member(7L));

            // when
            MvcTestResult response = withdraw(me);

            // then
            assertThat(response).hasStatus(204);
            verify(kakao).unlink(7L);
            assertThat(response.getResponse().getCookie(LoginCookies.LOGIN).getMaxAge()).isZero();
        }

        @Test
        void 탈퇴하면_나를_가리키는_모든_테이블에서_내_것만_지운다() {
            // given
            Lesson lesson = save(lesson(save(StudioFixture.studio(save(RegionFixture.region("마포구"))))).create());
            Member me = save(MemberFixture.member(1L));
            Member other = save(MemberFixture.member(2L));
            save(Wish.create(me, lesson));
            save(Wish.create(other, lesson));
            // 회원을 가리키는 테이블을 새로 만들면 여기서 실패한다. 그 테이블에도 me와 other의 행을 하나씩 넣는다
            assertThat(countRowsByTable(me)).isNotEmpty().doesNotContainValue(0L);

            // when
            withdraw(me);

            // then
            assertThat(countRowsByTable(me).values()).containsOnly(0L);
            assertThat(countRowsByTable(other)).doesNotContainValue(0L);
            assertThat(em.find(Member.class, me.getId())).isNull();
            assertThat(em.find(Member.class, other.getId())).isNotNull();
        }

        @Test
        void 두_번_탈퇴해도_204를_준다() {
            // given
            Member me = save(MemberFixture.member(1L));
            withdraw(me);

            // when
            MvcTestResult response = withdraw(me);

            // then
            assertThat(response).hasStatus(204);
        }

        @Test
        void 카카오_연결을_끊지_못하면_503을_주고_탈퇴되지_않는다() {
            // given
            Member me = save(MemberFixture.member(7L));
            willThrow(new BusinessException(CommonErrorCode.EXTERNAL_SERVICE_UNAVAILABLE)).given(kakao).unlink(7L);

            // when
            MvcTestResult response = withdraw(me);

            // then
            assertError(response, 503, "EXTERNAL_SERVICE_UNAVAILABLE");
            assertThat(em.find(Member.class, me.getId())).isNotNull();
        }
    }

    private MvcTestResult withdraw(Member member) {
        return mvc.delete().uri("/members/me").cookie(login(member.getId())).exchange();
    }

    /** members를 외래 키로 가리키는 테이블마다 이 회원의 행이 몇 개인지 센다. */
    private Map<String, Long> countRowsByTable(Member member) {
        var countByTable = new HashMap<String, Long>();
        jdbc.query(
                """
                select conrelid::regclass as table_name, attname as column_name from pg_constraint
                join pg_attribute on attrelid = conrelid and attnum = conkey[1]
                where contype = 'f' and confrelid = 'members'::regclass
                """,
                row -> {
                    String table = row.getString("table_name");
                    String sql = "select count(*) from " + table + " where " + row.getString("column_name") + " = ?";
                    countByTable.put(table, jdbc.queryForObject(sql, Long.class, member.getId()));
                });
        return countByTable;
    }

    /** 웹을 열고 새로 받은 로그인 쿠키. */
    private Cookie renewLogin(Cookie cookie) {
        return getMe(cookie).getResponse().getCookie(LoginCookies.LOGIN);
    }
}
