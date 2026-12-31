package org.sopt.loop.domain.lesson.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.LessonFixture.lesson;

import jakarta.servlet.http.Cookie;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.member.entity.Member;
import org.sopt.loop.domain.region.entity.Region;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.domain.wish.entity.Wish;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.DancerFixture;
import org.sopt.loop.support.GenreFixture;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.MemberFixture;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.SongFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class LessonApiTest extends IntegrationTest {
    private static final LocalDateTime TOMORROW = LocalDateTime.of(2027, 1, 21, 0, 0);

    private Region seoul;
    private Region mapo;
    private Studio studio;

    @BeforeEach
    void saveStudio() {
        seoul = save(RegionFixture.region("서울"));
        mapo = save(RegionFixture.region("마포구", seoul));
        studio = save(StudioFixture.studio(mapo));
    }

    @Test
    void 로그인하면_내가_찜한_수업만_찜으로_표시한다() {
        // given
        Member me = save(MemberFixture.member(1L));
        Member other = save(MemberFixture.member(2L));
        Lesson mine = save(lesson(studio).create());
        Lesson others = save(lesson(studio).create());
        save(Wish.create(me, mine));
        save(Wish.create(other, others));
        Cookie token = login(me.getId());

        // when
        MvcTestResult list = mvc.get().uri("/lessons").cookie(token).exchange();
        MvcTestResult myDetail = mvc.get().uri("/lessons/" + mine.getId()).cookie(token).exchange();
        MvcTestResult othersDetail = mvc.get().uri("/lessons/" + others.getId()).cookie(token).exchange();

        // then
        assertThat(list).bodyJson().extractingPath("$.data.lessons[*].wished").isEqualTo(List.of(true, false));
        assertThat(myDetail).bodyJson().extractingPath("$.data.wished").isEqualTo(true);
        assertThat(othersDetail).bodyJson().extractingPath("$.data.wished").isEqualTo(false);
    }

    @Nested
    class 수업_목록 {
        @Test
        void 비회원도_수업_카드에_필요한_값을_모두_받는다() {
            // given
            Song song = save(SongFixture.song());
            Genre genre = save(GenreFixture.genre("왁킹"));
            Dancer dancer = save(DancerFixture.dancer("김하나", "Hana"));
            Lesson lesson =
                    save(
                            lesson(studio)
                                    .song(song)
                                    .coupon(save(CouponFixture.coupon(studio)))
                                    .difficulty(2)
                                    .price(25000)
                                    .create());
            save(LessonGenre.create(lesson, genre));
            save(LessonDancer.create(lesson, dancer));

            // when
            MvcTestResult response = mvc.get().uri("/lessons").exchange();

            // then
            assertData(
                    response,
                    200,
                    """
                    {"lessons":[{
                      "id":%d,"status":"OPEN","substituted":false,"rescheduled":false,
                      "genres":[{"id":%d,"name":"왁킹"}],"difficulty":2,
                      "song":{"id":%d,"titleKo":"하입 보이","titleEn":"Hype Boy","artistKo":"뉴진스","artistEn":"NewJeans"},
                      "dancers":[{"id":%d,"nameKo":"김하나","nameEn":"Hana","instagramUrl":null}],
                      "startsAt":"2027-01-21T19:30:00+09:00","endsAt":"2027-01-21T21:00:00+09:00",
                      "previousDancerNames":null,"previousStartsAt":null,"previousEndsAt":null,
                      "studio":{"id":%d,"name":"마포구 학원","region":{"id":%d,"name":"마포구"},
                        "address":null,"instagramUrl":null,"logoUrl":"https://image.test/logo.webp"},
                      "price":25000,"imageUrl":null,"couponAvailable":true,"wished":false}],
                     "page":0,"size":20,"totalCount":1,"hasNext":false}
                    """
                            .formatted(
                                    lesson.getId(),
                                    genre.getId(),
                                    song.getId(),
                                    dancer.getId(),
                                    studio.getId(),
                                    mapo.getId()));
        }

        @Test
        void 목록은_끝난_수업만_빼고_빠른_일정순으로_준다() {
            // given
            Lesson canceled = save(lesson(studio).startsAt(NOW.plusHours(3)).canceled().create());
            Lesson closed = save(lesson(studio).startsAt(NOW.plusHours(2)).closed().create());
            Lesson endingSoon = save(lesson(studio).startsAt(NOW.plusSeconds(1)).create());
            save(lesson(studio).startsAt(NOW).create());

            // when
            MvcTestResult response = getLessons("");

            // then
            assertThat(idsOf(response, "lessons"))
                    .containsExactly(endingSoon.getId(), closed.getId(), canceled.getId());
        }

        @Test
        void 운영자가_지운_수업은_목록과_검색과_전체_개수에서_뺀다() {
            // given
            Song song = save(SongFixture.song());
            Lesson remaining = save(lesson(studio).song(song).create());
            save(lesson(studio).song(song).deleted().create());

            // when
            MvcTestResult all = getLessons("");
            MvcTestResult searched = getLessons("?keyword=하입보");

            // then
            assertThat(idsOf(all, "lessons")).containsExactly(remaining.getId());
            assertThat(all).bodyJson().extractingPath("$.data.totalCount").isEqualTo(1);
            assertThat(idsOf(searched, "lessons")).containsExactly(remaining.getId());
            assertThat(searched).bodyJson().extractingPath("$.data.totalCount").isEqualTo(1);
        }

        @Test
        void 페이지를_넘기면_이어지는_수업을_주고_마지막이면_다음이_없다() {
            // given
            List<Long> lessonIds = IntStream.range(0, 3).mapToObj(i -> save(lesson(studio).create()).getId()).toList();

            // when
            MvcTestResult first = getLessons("?page=0&size=2");
            MvcTestResult last = getLessons("?page=1&size=2");

            // then
            assertThat(idsOf(first, "lessons")).isEqualTo(lessonIds.subList(0, 2));
            assertThat(first).bodyJson().extractingPath("$.data.hasNext").isEqualTo(true);
            assertThat(idsOf(last, "lessons")).isEqualTo(lessonIds.subList(2, 3));
            assertThat(last).bodyJson().extractingPath("$.data.hasNext").isEqualTo(false);
            assertThat(last).bodyJson().extractingPath("$.data.totalCount").isEqualTo(3);
        }

        @Test
        void 정한_범위를_넘는_페이지를_부르면_400을_준다() {
            // when
            MvcTestResult response = mvc.get().uri("/lessons?page=10001").exchange();

            // then
            assertError(response, 400, "INVALID_REQUEST");
        }

        @Test
        void 낮은_가격순이면_가격을_모르는_수업을_맨_뒤에_준다() {
            // given
            Lesson unknown = save(lesson(studio).create());
            Lesson expensive = save(lesson(studio).price(30000).create());
            Lesson free = save(lesson(studio).price(0).create());

            // when
            MvcTestResult response = getLessons("?sort=LOWEST_PRICE");

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(free.getId(), expensive.getId(), unknown.getId());
        }

        @Test
        void 검색어가_곡이나_댄서의_이름에_들어_있는_수업만_준다() {
            // given
            Lesson bySong = save(lesson(studio).song(save(SongFixture.song())).create());
            Lesson byDancer = save(lesson(studio).create());
            save(LessonDancer.create(byDancer, save(DancerFixture.dancer("박 두리", "Duri Park"))));

            // when
            MvcTestResult titleKo = getLessons("?keyword=하입보");
            MvcTestResult artistEn = getLessons("?keyword=New JEANS");
            MvcTestResult dancer = getLessons("?keyword=박두리");
            MvcTestResult percent = getLessons("?keyword={keyword}", "%");

            // then
            assertThat(idsOf(titleKo, "lessons")).containsExactly(bySong.getId());
            assertThat(idsOf(artistEn, "lessons")).containsExactly(bySong.getId());
            assertThat(idsOf(dancer, "lessons")).containsExactly(byDancer.getId());
            assertThat(idsOf(percent, "lessons")).isEmpty();
        }

        @Test
        void 날짜를_고르면_그날_시작하는_수업만_준다() {
            // given
            save(lesson(studio).startsAt(TOMORROW.minusSeconds(1)).create());
            Lesson first = save(lesson(studio).startsAt(TOMORROW).create());
            Lesson last = save(lesson(studio).startsAt(TOMORROW.plusDays(1).minusSeconds(1)).create());
            save(lesson(studio).startsAt(TOMORROW.plusDays(1)).create());

            // when
            MvcTestResult response = getLessons("?date=2027-01-21");

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(first.getId(), last.getId());
        }

        @Test
        void 상위_장르를_고르면_세부_장르까지_주고_세부_장르도_고르면_그것만_준다() {
            // given
            Genre street = save(GenreFixture.genre("스트릿"));
            Genre waacking = save(GenreFixture.genre("왁킹", street));
            Lesson streetLesson = saveLessonOf(street);
            Lesson waackingLesson = saveLessonOf(waacking);
            saveLessonOf(save(GenreFixture.genre("코레오")));

            // when
            MvcTestResult parentOnly = getLessons("?genreIds=" + street.getId());
            MvcTestResult both = getLessons("?genreIds=" + street.getId() + "&genreIds=" + waacking.getId());

            // then
            assertThat(idsOf(parentOnly, "lessons")).containsExactly(streetLesson.getId(), waackingLesson.getId());
            assertThat(idsOf(both, "lessons")).containsExactly(waackingLesson.getId());
        }

        @Test
        void 구를_고르면_그_구만_주고_서울을_고르면_모든_구를_준다() {
            // given
            Lesson inMapo = save(lesson(studio).create());
            Studio songpaStudio = save(StudioFixture.studio(save(RegionFixture.region("송파구", seoul))));
            Lesson inSongpa = save(lesson(songpaStudio).create());

            // when
            MvcTestResult mapoOnly = getLessons("?regionId=" + mapo.getId());
            MvcTestResult all = getLessons("?regionId=" + seoul.getId());

            // then
            assertThat(idsOf(mapoOnly, "lessons")).containsExactly(inMapo.getId());
            assertThat(idsOf(all, "lessons")).containsExactly(inMapo.getId(), inSongpa.getId());
        }

        @Test
        void 시간대를_고르면_12시부터는_오후_18시부터는_저녁이다() {
            // given
            Lesson morning = save(lesson(studio).startsAt(TOMORROW.withHour(11).withMinute(59)).create());
            Lesson noon = save(lesson(studio).startsAt(TOMORROW.withHour(12)).create());
            Lesson evening = save(lesson(studio).startsAt(TOMORROW.withHour(18)).create());

            // when
            MvcTestResult mornings = getLessons("?timeSlot=MORNING");
            MvcTestResult afternoons = getLessons("?timeSlot=AFTERNOON");
            MvcTestResult evenings = getLessons("?timeSlot=EVENING");

            // then
            assertThat(idsOf(mornings, "lessons")).containsExactly(morning.getId());
            assertThat(idsOf(afternoons, "lessons")).containsExactly(noon.getId());
            assertThat(idsOf(evenings, "lessons")).containsExactly(evening.getId());
        }

        @Test
        void 난이도나_가격을_고르면_맞는_수업만_주고_값을_모르는_수업은_뺀다() {
            // given
            save(lesson(studio).create());
            Lesson cheap = save(lesson(studio).difficulty(1).price(20000).create());
            Lesson expensive = save(lesson(studio).difficulty(2).price(30000).create());

            // when
            MvcTestResult difficulty = getLessons("?difficulty=2");
            MvcTestResult minPrice = getLessons("?minPrice=30000");
            MvcTestResult maxPrice = getLessons("?maxPrice=20000");

            // then
            assertThat(idsOf(difficulty, "lessons")).containsExactly(expensive.getId());
            assertThat(idsOf(minPrice, "lessons")).containsExactly(expensive.getId());
            assertThat(idsOf(maxPrice, "lessons")).containsExactly(cheap.getId());
        }

        @Test
        void 신청_가능한_수업만_고르면_마감과_휴강을_뺀다() {
            // given
            Lesson open = save(lesson(studio).create());
            save(lesson(studio).closed().create());
            save(lesson(studio).canceled().create());

            // when
            MvcTestResult response = getLessons("?openOnly=true");

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(open.getId());
        }

        @Test
        void 쿠폰_수업만_고르면_소진된_쿠폰까지_쿠폰이_붙은_수업만_준다() {
            // given
            save(lesson(studio).create());
            Lesson available = save(lesson(studio).coupon(save(CouponFixture.coupon(studio))).create());
            Lesson soldOut = save(lesson(studio).coupon(save(CouponFixture.soldOutCoupon(studio))).create());

            // when
            MvcTestResult response = getLessons("?couponOnly=true");

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(available.getId(), soldOut.getId());
        }

        @Test
        void 비어_있는_조건을_보내면_안_보낸_것과_같다() {
            // given
            Lesson lesson = save(lesson(studio).create());

            // when
            MvcTestResult response =
                    getLessons(
                            "?keyword=&date=&genreIds=&regionId=&timeSlot=&difficulty=&minPrice=&maxPrice=&openOnly=&couponOnly=&sort=&page=&size=");

            // then
            assertThat(idsOf(response, "lessons")).containsExactly(lesson.getId());
        }

        @Test
        void 최소_가격이_최대_가격보다_크면_400을_준다() {
            // when
            MvcTestResult response = mvc.get().uri("/lessons?minPrice=2&maxPrice=1").exchange();

            // then
            assertError(response, 400, "LESSON_PRICE_RANGE_INVALID");
        }

        @Test
        void 수업이_늘어도_목록의_쿼리_수는_그대로다() {
            // given
            Cookie token = login(save(MemberFixture.member(1L)).getId());
            saveLessonWithEverything("하나");
            MvcTestResult before = mvc.get().uri("/lessons").cookie(token).exchange();
            saveLessonWithEverything("둘");
            saveLessonWithEverything("셋");

            // when
            MvcTestResult after = mvc.get().uri("/lessons").cookie(token).exchange();

            // then
            assertThat(queriesOf(after)).isEqualTo(queriesOf(before));
        }
    }

    @Nested
    class 수업_상세 {
        @Test
        void 비회원도_수업_상세를_받는다() {
            // given
            Song song = save(SongFixture.song());
            Coupon coupon = save(CouponFixture.coupon(studio));
            Genre genre = save(GenreFixture.genre("왁킹"));
            Dancer dancer = save(DancerFixture.dancer("박두리"));
            Lesson lesson = lesson(studio).song(song).coupon(coupon).onsiteGuide("1층에서 접수").create();
            lesson.substitute("김하나", "박두리");
            lesson.reschedule(TOMORROW.withHour(20), TOMORROW.withHour(21));
            save(lesson);
            save(LessonGenre.create(lesson, genre));
            save(LessonDancer.create(lesson, dancer));

            // when
            MvcTestResult response = mvc.get().uri("/lessons/" + lesson.getId()).exchange();

            // then
            assertData(
                    response,
                    200,
                    """
                    {"id":%d,"status":"OPEN","substituted":true,"rescheduled":true,
                     "genres":[{"id":%d,"name":"왁킹"}],"difficulty":null,
                     "song":{"id":%d,"titleKo":"하입 보이","titleEn":"Hype Boy","artistKo":"뉴진스","artistEn":"NewJeans"},
                     "dancers":[{"id":%d,"nameKo":"박두리","nameEn":null,"instagramUrl":null}],
                     "startsAt":"2027-01-21T20:00:00+09:00","endsAt":"2027-01-21T21:00:00+09:00",
                     "previousDancerNames":"김하나",
                     "previousStartsAt":"2027-01-21T19:30:00+09:00","previousEndsAt":"2027-01-21T21:00:00+09:00",
                     "studio":{"id":%d,"name":"마포구 학원","region":{"id":%d,"name":"마포구"},
                       "address":null,"instagramUrl":null,"logoUrl":"https://image.test/logo.webp"},
                     "price":null,"refundPolicy":null,"imageUrl":null,
                     "applyUrl":"https://apply.test/1","onsiteGuide":"1층에서 접수",
                     "coupon":{"id":%d,"discountText":"5,000원 할인","usageGuide":null,
                       "couponUrl":"https://coupon.test/1","soldOut":false},
                     "checkedAt":"2027-01-19T12:00:00+09:00","wished":false}
                    """
                            .formatted(
                                    lesson.getId(),
                                    genre.getId(),
                                    song.getId(),
                                    dancer.getId(),
                                    studio.getId(),
                                    mapo.getId(),
                                    coupon.getId()));
        }

        @Test
        void 곡과_쿠폰과_댄서가_없는_수업도_상세를_받는다() {
            // given
            Lesson lesson = save(lesson(studio).create());

            // when
            MvcTestResult response = mvc.get().uri("/lessons/" + lesson.getId()).exchange();

            // then
            assertThat(response)
                    .hasStatusOk()
                    .bodyJson()
                    .isLenientlyEqualTo(
                            """
                            {"data":{"song":null,"coupon":null,"genres":[],"dancers":[]}}
                            """);
        }

        @Test
        void 없거나_운영자가_지운_수업의_상세를_부르면_404를_준다() {
            // given
            Lesson deleted = save(lesson(studio).deleted().create());

            // when
            MvcTestResult unknown = mvc.get().uri("/lessons/999999").exchange();
            MvcTestResult response = mvc.get().uri("/lessons/" + deleted.getId()).exchange();

            // then
            assertError(unknown, 404, "LESSON_NOT_FOUND");
            assertError(response, 404, "LESSON_NOT_FOUND");
        }
    }

    @Nested
    class 마지막_확인_시각 {
        @Test
        void 확인_시각을_부르면_지운_수업을_빼고_가장_늦은_것을_준다() {
            // given
            Lesson latest = lesson(studio).create();
            latest.markChecked(LocalDateTime.of(2027, 1, 19, 14, 0));
            save(latest);
            save(lesson(studio).create());
            Lesson deleted = lesson(studio).deleted().create();
            deleted.markChecked(LocalDateTime.of(2027, 1, 19, 15, 0));
            save(deleted);

            // when
            MvcTestResult response = mvc.get().uri("/lessons/checked-at").exchange();

            // then
            assertData(response, 200, "{\"checkedAt\":\"2027-01-19T14:00:00+09:00\"}");
        }
    }

    private Lesson saveLessonOf(Genre genre) {
        Lesson lesson = save(lesson(studio).create());
        save(LessonGenre.create(lesson, genre));
        return lesson;
    }

    private MvcTestResult getLessons(String query, Object... values) {
        return mvc.get().uri("/lessons" + query, values).exchange();
    }
}
