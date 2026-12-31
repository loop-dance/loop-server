package org.sopt.loop.domain.wish.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.LessonFixture.lesson;

import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.domain.wish.entity.Wish;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.MemberFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class WishApiTest extends IntegrationTest {
    private Studio studio;
    private Member me;
    private Member other;

    @BeforeEach
    void saveMembers() {
        studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
        me = save(MemberFixture.member(1L));
        other = save(MemberFixture.member(2L));
    }

    @Nested
    class 찜하기 {
        @Test
        void 두_번_찜해도_204를_주고_한_번만_저장한다() {
            // given
            Lesson lesson = save(lesson(studio).create());

            // when
            MvcTestResult first = put(me, lesson.getId());
            MvcTestResult second = put(me, lesson.getId());

            // then
            assertThat(first).hasStatus(204);
            assertThat(second).hasStatus(204);
            assertThat(em.createQuery("select w from Wish w", Wish.class).getResultList())
                    .singleElement()
                    .extracting(wish -> wish.getMember().getId(), wish -> wish.getLesson().getId())
                    .containsExactly(me.getId(), lesson.getId());
        }

        @Test
        void 다른_회원이_찜한_수업도_찜할_수_있다() {
            // given
            Lesson lesson = save(lesson(studio).create());
            save(Wish.create(other, lesson));

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(countWishes(me)).isEqualTo(1);
            assertThat(countWishes(other)).isEqualTo(1);
        }

        @Test
        void 없거나_운영자가_지운_수업을_찜하면_404를_준다() {
            // given
            Lesson deleted = save(lesson(studio).deleted().create());

            // when
            MvcTestResult unknown = put(me, 999999L);
            MvcTestResult response = put(me, deleted.getId());

            // then
            assertError(unknown, 404, "LESSON_NOT_FOUND");
            assertError(response, 404, "LESSON_NOT_FOUND");
            assertThat(countWishes(me)).isZero();
        }

        @Test
        void 휴강한_수업을_찜하면_409를_준다() {
            // given
            Lesson lesson = save(lesson(studio).canceled().create());

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertError(response, 409, "LESSON_CANCELED");
            assertThat(countWishes(me)).isZero();
        }

        @Test
        void 마감한_수업을_찜하면_409를_준다() {
            // given
            Lesson lesson = save(lesson(studio).closed().create());

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertError(response, 409, "LESSON_CLOSED");
            assertThat(countWishes(me)).isZero();
        }

        @Test
        void 종료된_수업을_찜하면_409를_준다() {
            // given
            Lesson lesson = save(lesson(studio).startsAt(NOW).create());

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertError(response, 409, "LESSON_ENDED");
            assertThat(countWishes(me)).isZero();
        }

        @Test
        void 이미_찜한_수업은_휴강한_뒤에_다시_찜해도_204를_준다() {
            // given
            Lesson lesson = save(lesson(studio).canceled().create());
            save(Wish.create(me, lesson));

            // when
            MvcTestResult response = put(me, lesson.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(countWishes(me)).isEqualTo(1);
        }

        @Test
        void 동시에_여러_번_찜해도_모두_204를_주고_하나만_저장한다() {
            // given
            Lesson lesson = save(lesson(studio).create());

            // when
            List<Integer> statuses = sendTogether(8, i -> put(me, lesson.getId()));

            // then
            assertThat(statuses).containsOnly(204);
            assertThat(countWishes(me)).isEqualTo(1);
        }

        @Test
        void 탈퇴한_회원의_토큰으로_찜하면_401을_준다() {
            // given
            Lesson lesson = save(lesson(studio).create());
            Cookie token = login(999999L);

            // when
            MvcTestResult response = mvc.put().uri("/lessons/" + lesson.getId() + "/wish").cookie(token).exchange();

            // then
            assertError(response, 401, "UNAUTHENTICATED");
        }
    }

    @Nested
    class 찜_해제 {
        @Test
        void 찜을_해제해도_다른_회원의_찜은_남는다() {
            // given
            Lesson lesson = save(lesson(studio).create());
            save(Wish.create(me, lesson));
            save(Wish.create(other, lesson));

            // when
            MvcTestResult response = delete(me, lesson.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(countWishes(me)).isZero();
            assertThat(countWishes(other)).isEqualTo(1);
        }

        @Test
        void 운영자가_지운_수업의_찜도_해제할_수_있다() {
            // given
            Lesson lesson = save(lesson(studio).deleted().create());
            save(Wish.create(me, lesson));

            // when
            MvcTestResult response = delete(me, lesson.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(countWishes(me)).isZero();
        }
    }

    @Nested
    class 찜_목록 {
        @Test
        void 찜_목록은_빠른_일정순이고_종료된_수업은_맨_아래에_최근_순으로_준다() {
            // given
            Lesson endedLongAgo = save(lesson(studio).startsAt(NOW.minusDays(2)).create());
            Lesson justEnded = save(lesson(studio).startsAt(NOW).create());
            Lesson later = save(lesson(studio).startsAt(NOW.plusDays(2)).create());
            Lesson canceledSoon = save(lesson(studio).startsAt(NOW.plusDays(1)).canceled().create());
            saveWishes(endedLongAgo, justEnded, later, canceledSoon);

            // when
            MvcTestResult response = get(me);

            // then
            assertThat(idsOf(response, "lessons"))
                    .containsExactly(canceledSoon.getId(), later.getId(), justEnded.getId(), endedLongAgo.getId());
        }

        @Test
        void 운영자가_지운_수업도_DELETED로_남고_시작_시각_순서를_지킨다() {
            // given
            Lesson later = save(lesson(studio).startsAt(NOW.plusDays(2)).create());
            Lesson deleted = save(lesson(studio).startsAt(NOW.plusDays(1)).deleted().create());
            Lesson justEnded = save(lesson(studio).startsAt(NOW).create());
            Lesson endedAndDeleted = save(lesson(studio).startsAt(NOW.minusDays(1)).deleted().create());
            saveWishes(later, deleted, justEnded, endedAndDeleted);

            // when
            MvcTestResult response = get(me);

            // then
            assertThat(idsOf(response, "lessons"))
                    .containsExactly(deleted.getId(), later.getId(), justEnded.getId(), endedAndDeleted.getId());
            assertThat(response)
                    .bodyJson()
                    .extractingPath("$.data.lessons[*].status")
                    .isEqualTo(List.of("DELETED", "OPEN", "ENDED", "DELETED"));
        }

        @Test
        void 찜_목록에는_내가_찜한_수업만_있다() {
            // given
            Lesson mine = save(lesson(studio).create());
            save(Wish.create(me, mine));
            save(Wish.create(other, save(lesson(studio).create())));

            // when
            MvcTestResult response = get(me);

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(mine.getId());
            assertThat(response).bodyJson().extractingPath("$.data.lessons[0].wished").isEqualTo(true);
        }

        @Test
        void 찜이_늘어도_찜_목록의_쿼리_수는_그대로다() {
            // given
            saveWishes(saveLessonWithEverything("하나"));
            MvcTestResult before = get(me);
            saveWishes(saveLessonWithEverything("둘"), saveLessonWithEverything("셋"));

            // when
            MvcTestResult after = get(me);

            // then
            assertThat(queriesOf(after)).isEqualTo(queriesOf(before));
        }
    }

    private void saveWishes(Lesson... lessons) {
        for (Lesson lesson : lessons) {
            save(Wish.create(me, lesson));
        }
    }

    private MvcTestResult put(Member member, Long lessonId) {
        return mvc.put().uri("/lessons/" + lessonId + "/wish").cookie(login(member.getId())).exchange();
    }

    private MvcTestResult delete(Member member, Long lessonId) {
        return mvc.delete().uri("/lessons/" + lessonId + "/wish").cookie(login(member.getId())).exchange();
    }

    private MvcTestResult get(Member member) {
        return mvc.get().uri("/wishes").cookie(login(member.getId())).exchange();
    }

    private long countWishes(Member member) {
        return em.createQuery("select count(w) from Wish w where w.member.id = :memberId", Long.class)
                .setParameter("memberId", member.getId())
                .getSingleResult();
    }
}
