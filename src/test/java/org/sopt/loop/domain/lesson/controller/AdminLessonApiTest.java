package org.sopt.loop.domain.lesson.controller;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.LessonFixture.lesson;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.dancer.entity.Dancer;
import org.sopt.loop.domain.genre.entity.Genre;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.lesson.entity.LessonChange;
import org.sopt.loop.domain.lesson.entity.LessonDancer;
import org.sopt.loop.domain.lesson.entity.LessonGenre;
import org.sopt.loop.domain.song.entity.Song;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.DancerFixture;
import org.sopt.loop.support.GenreFixture;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.SongFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AdminLessonApiTest extends IntegrationTest {
    private static final LocalDateTime STARTS_AT = LocalDateTime.of(2027, 1, 21, 19, 30);

    private Studio studio;
    private Dancer hana;
    private Dancer duri;
    private Genre genre;
    private Lesson lesson;

    @BeforeEach
    void saveLesson() {
        studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
        hana = save(DancerFixture.dancer("김하나"));
        duri = save(DancerFixture.dancer(null, "Duri"));
        genre = save(GenreFixture.genre("코레오"));
        lesson = save(lesson(studio).startsAt(STARTS_AT).create());
        save(LessonGenre.create(lesson, genre));
        save(LessonDancer.create(lesson, hana));
    }

    @Test
    void 없는_수업을_보거나_고치거나_지우면_404를_준다() {
        // when
        MvcTestResult read = get(999999L);
        MvcTestResult updated = put(999999L, readForm());
        MvcTestResult deleted = delete(999999L);

        // then
        assertError(read, 404, "LESSON_NOT_FOUND");
        assertError(updated, 404, "LESSON_NOT_FOUND");
        assertError(deleted, 404, "LESSON_NOT_FOUND");
    }

    @Test
    void 다른_학원의_쿠폰으로_등록하거나_고치면_400을_주고_아무것도_바꾸지_않는다() {
        // given
        Studio otherStudio = save(StudioFixture.studio(save(RegionFixture.region("송파구"))));
        Coupon coupon = save(CouponFixture.coupon(otherStudio));

        // when
        MvcTestResult created = create(Map.of("couponId", coupon.getId()));
        MvcTestResult updated = update(Map.of("closed", true, "couponId", coupon.getId()));

        // then
        assertError(created, 400, "LESSON_COUPON_INVALID");
        assertError(updated, 400, "LESSON_COUPON_INVALID");
        assertThat(findLastLesson().getId()).isEqualTo(lesson.getId());
        assertThat(findLesson().isClosed()).isFalse();
    }

    @Test
    void 없는_번호로_등록하거나_고치면_무엇이_없는지_404로_알려준다() {
        // given
        Map<String, Object> noSong = Map.of("songId", 999999);
        Map<String, Object> noCoupon = Map.of("couponId", 999999);
        Map<String, Object> noGenre = Map.of("genreIds", List.of(genre.getId(), 999999));
        Map<String, Object> noDancer = Map.of("dancerIds", List.of(hana.getId(), 999999));

        // when & then
        assertError(create(Map.of("studioId", 999999)), 404, "STUDIO_NOT_FOUND");
        assertError(create(noSong), 404, "SONG_NOT_FOUND");
        assertError(create(noCoupon), 404, "COUPON_NOT_FOUND");
        assertError(create(noGenre), 404, "GENRE_NOT_FOUND");
        assertError(create(noDancer), 404, "DANCER_NOT_FOUND");
        assertError(update(noSong), 404, "SONG_NOT_FOUND");
        assertError(update(noCoupon), 404, "COUPON_NOT_FOUND");
        assertError(update(noGenre), 404, "GENRE_NOT_FOUND");
        assertError(update(noDancer), 404, "DANCER_NOT_FOUND");
    }

    @Test
    void 끝이_시작보다_늦지_않게_등록하거나_고치면_400을_준다() {
        // when
        MvcTestResult created = create(Map.of("endsAt", STARTS_AT));
        MvcTestResult updated = update(Map.of("endsAt", STARTS_AT));

        // then
        assertError(created, 400, "LESSON_TIME_INVALID");
        assertError(updated, 400, "LESSON_TIME_INVALID");
        assertThat(findLastLesson().getId()).isEqualTo(lesson.getId());
        assertThat(findLesson().getEndsAt()).isEqualTo(STARTS_AT.plusMinutes(90));
    }

    @Test
    void 신청_방법을_모두_비워_등록하거나_고치면_400을_준다() {
        // when
        MvcTestResult created = create(Map.of("applyUrl", ""));
        MvcTestResult updated = update(Map.of("applyUrl", ""));

        // then
        assertError(created, 400, "LESSON_APPLY_METHOD_REQUIRED");
        assertError(updated, 400, "LESSON_APPLY_METHOD_REQUIRED");
        assertThat(findLastLesson().getId()).isEqualTo(lesson.getId());
        assertThat(findLesson().getApplyUrl()).isEqualTo("https://apply.test/1");
    }

    @Nested
    class 수정할_수업_조회 {
        @Test
        void 수정_화면을_열면_지금_값을_모두_준다() {
            // when
            MvcTestResult response = get(lesson.getId());

            // then
            assertData(
                    response,
                    200,
                    """
                    {"id":%d,"songId":null,"couponId":null,"genreIds":[%d],"dancerIds":[%d],
                     "startsAt":"2027-01-21T19:30:00+09:00","endsAt":"2027-01-21T21:00:00+09:00",
                     "difficulty":null,"price":null,"refundPolicy":null,"imageUrl":null,
                     "applyUrl":"https://apply.test/1","onsiteGuide":null,"closed":false,"canceled":false,"version":0}
                    """
                            .formatted(lesson.getId(), genre.getId(), hana.getId()));
        }
    }

    @Nested
    class 수업_등록 {
        @Test
        void 수업을_등록하면_번호를_주고_보낸_값을_모두_저장한다() {
            // given
            Song song = save(SongFixture.song());
            Coupon coupon = save(CouponFixture.coupon(studio));

            // when
            MvcTestResult response =
                    create(
                            Map.ofEntries(
                                    entry("songId", song.getId()),
                                    entry("couponId", coupon.getId()),
                                    entry("dancerIds", List.of(hana.getId(), duri.getId(), hana.getId())),
                                    entry("difficulty", 5),
                                    entry("price", 0),
                                    entry("refundPolicy", "하루 전까지 환불"),
                                    entry("imageUrl", "https://image.test/1.webp"),
                                    entry("onsiteGuide", "1층에서 접수")));

            // then
            Lesson created = findLastLesson();
            assertData(response, 201, "{\"id\":" + created.getId() + "}");
            assertData(
                    get(created.getId()),
                    200,
                    """
                    {"id":%d,"songId":%d,"couponId":%d,"genreIds":[%d],"dancerIds":[%d,%d],
                     "startsAt":"2027-01-21T19:30:00+09:00","endsAt":"2027-01-21T21:00:00+09:00",
                     "difficulty":5,"price":0,"refundPolicy":"하루 전까지 환불","imageUrl":"https://image.test/1.webp",
                     "applyUrl":"https://apply.test/1","onsiteGuide":"1층에서 접수","closed":false,"canceled":false,"version":0}
                    """
                            .formatted(
                                    created.getId(),
                                    song.getId(),
                                    coupon.getId(),
                                    genre.getId(),
                                    hana.getId(),
                                    duri.getId()));
            assertThat(created.getStudio().getId()).isEqualTo(studio.getId());
            assertThat(created.getCheckedAt()).isEqualTo(NOW);
        }
    }

    @Nested
    class 수업_수정 {
        @Test
        void 수정하면_보낸_값으로_모두_바꾸고_확인_시각을_남긴다() {
            // given
            Song song = save(SongFixture.song());
            Coupon coupon = save(CouponFixture.coupon(studio));
            Genre popping = save(GenreFixture.genre("팝핑"));
            Map<String, Object> form = readForm();
            form.put("songId", song.getId());
            form.put("couponId", coupon.getId());
            form.put("genreIds", List.of(genre.getId(), popping.getId()));
            form.put("difficulty", 1);
            form.put("price", 1000);
            form.put("refundPolicy", "환불 없음");
            form.put("imageUrl", "https://image.test/new.webp");
            form.put("onsiteGuide", "2층에서 접수");
            form.put("closed", true);
            form.put("applyUrl", null);

            // when
            MvcTestResult response = put(lesson.getId(), form);

            // then
            assertThat(response).hasStatus(204);
            Map<String, Object> saved = readForm();
            assertThat(saved.remove("version")).isEqualTo(1);
            form.remove("version");
            assertThat(json.writeValueAsString(saved)).isEqualTo(json.writeValueAsString(form));
            assertThat(findLesson().getCheckedAt()).isEqualTo(NOW);
        }

        @Test
        void 댄서와_시간과_휴강을_고치면_바뀌기_전_값을_한_행으로_기록한다() {
            // when
            MvcTestResult response =
                    update(
                            Map.of(
                                    "canceled", true,
                                    "dancerIds", List.of(duri.getId()),
                                    "startsAt", STARTS_AT.plusHours(1),
                                    "endsAt", STARTS_AT.plusHours(2)));

            // then
            assertThat(response).hasStatus(204);
            assertThat(findLesson())
                    .extracting(Lesson::getPreviousStartsAt, Lesson::getPreviousEndsAt, Lesson::getPreviousDancerNames)
                    .containsExactly(STARTS_AT, STARTS_AT.plusMinutes(90), "김하나");
            assertThat(findChanges())
                    .singleElement()
                    .extracting(
                            LessonChange::getCanceled,
                            LessonChange::getPreviousStartsAt,
                            LessonChange::getPreviousEndsAt,
                            LessonChange::getPreviousDancerNames)
                    .containsExactly(true, STARTS_AT, STARTS_AT.plusMinutes(90), "김하나");
        }

        @Test
        void 비어_있던_곡을_넣으면_화면에_보이고_곡_공개로_기록한다() {
            // given
            Song song = save(SongFixture.song());

            // when
            MvcTestResult response = update(Map.of("songId", song.getId()));

            // then
            assertThat(response).hasStatus(204);
            assertThat(findLesson().getSong().getId()).isEqualTo(song.getId());
            assertThat(findChanges()).extracting(LessonChange::getSongRevealed).containsExactly(true);
        }

        @Test
        void 이미_있는_곡을_다른_곡으로_고치면_곡_공개로_기록하지_않는다() {
            // given
            update(Map.of("songId", save(SongFixture.song()).getId()));

            // when
            MvcTestResult response = update(Map.of("songId", save(SongFixture.song()).getId()));

            // then
            assertThat(response).hasStatus(204);
            assertThat(findChanges()).hasSize(1);
        }

        @Test
        void 댄서와_시간과_휴강이_그대로면_변경을_기록하지_않는다() {
            // when
            MvcTestResult response = update(Map.of("closed", true, "price", 1000));

            // then
            assertThat(response).hasStatus(204);
            assertThat(findChanges()).isEmpty();
        }

        @Test
        void 화면을_연_뒤_다른_사람이_먼저_고쳤으면_409를_준다() {
            // given
            Map<String, Object> staleForm = readForm();
            staleForm.put("price", 1);
            update(Map.of("price", 2));

            // when
            MvcTestResult response = put(lesson.getId(), staleForm);

            // then
            assertError(response, 409, "CONFLICT");
            assertThat(findLesson().getPrice()).isEqualTo(2);
        }

        @Test
        void 여럿이_동시에_고치면_하나만_저장하고_나머지는_409를_준다() {
            // given
            List<Map<String, Object>> forms =
                    Stream.of(hana, duri, hana, duri, hana, duri, hana, duri)
                            .map(dancer -> {
                                Map<String, Object> form = readForm();
                                form.put("dancerIds", List.of(dancer.getId()));
                                form.put("canceled", true);
                                return form;
                            })
                            .toList();

            // when
            List<Integer> statuses = sendTogether(forms.size(), i -> put(lesson.getId(), forms.get(i)));

            // then
            assertThat(statuses).containsOnly(204, 409).containsOnlyOnce(204);
            assertThat(findChanges()).hasSize(1);
        }
    }

    @Nested
    class 수업_삭제 {
        @Test
        void 수업을_지우면_행은_남기고_지운_시각을_저장한다() {
            // when
            MvcTestResult response = delete(lesson.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(findLesson().getDeletedAt()).isEqualTo(NOW);
        }

        @Test
        void 지운_수업을_보거나_고치거나_다시_지우면_404를_주고_아무것도_바꾸지_않는다() {
            // given
            Map<String, Object> form = readForm();
            form.put("price", 1);
            delete(lesson.getId());
            moveTo(NOW.plusHours(1));

            // when
            MvcTestResult read = get(lesson.getId());
            MvcTestResult updated = put(lesson.getId(), form);
            MvcTestResult deletedAgain = delete(lesson.getId());

            // then
            assertError(read, 404, "LESSON_NOT_FOUND");
            assertError(updated, 404, "LESSON_NOT_FOUND");
            assertError(deletedAgain, 404, "LESSON_NOT_FOUND");
            assertThat(findLesson().getPrice()).isNull();
            assertThat(findLesson().getDeletedAt()).isEqualTo(NOW);
        }

        /** 겹친 요청은 409, 먼저 지운 것이 저장된 뒤에 온 요청은 404다. */
        @Test
        void 여럿이_동시에_지우면_하나만_204를_준다() {
            // when
            List<Integer> statuses = sendTogether(8, i -> delete(lesson.getId()));

            // then
            assertThat(statuses).containsOnlyOnce(204).isSubsetOf(204, 404, 409);
        }
    }

    private MvcTestResult get(Long lessonId) {
        return mvc.get().uri("/admin/lessons/" + lessonId).cookie(loginAdmin()).exchange();
    }

    /** 꼭 필요한 값만 있는 등록 요청에 values를 더해 보낸다. */
    private MvcTestResult create(Map<String, Object> values) {
        var form = new HashMap<String, Object>();
        form.put("studioId", studio.getId());
        form.put("genreIds", List.of(genre.getId()));
        form.put("dancerIds", List.of(hana.getId()));
        form.put("startsAt", STARTS_AT);
        form.put("endsAt", STARTS_AT.plusMinutes(90));
        form.put("applyUrl", "https://apply.test/1");
        form.putAll(values);
        return post("/admin/lessons", form);
    }

    /** 수정 화면을 열어 changes만 고치고 저장한다. */
    private MvcTestResult update(Map<String, Object> changes) {
        Map<String, Object> form = readForm();
        form.putAll(changes);
        return put(lesson.getId(), form);
    }

    private MvcTestResult post(String uri, Map<String, Object> form) {
        return sendJson(HttpMethod.POST, uri, form, loginAdmin());
    }

    private MvcTestResult put(Long lessonId, Map<String, Object> form) {
        return sendJson(HttpMethod.PUT, "/admin/lessons/" + lessonId, form, loginAdmin());
    }

    private MvcTestResult delete(Long lessonId) {
        return mvc.delete().uri("/admin/lessons/" + lessonId).cookie(loginAdmin()).exchange();
    }

    /** 수정 화면이 받은 값. 고칠 것만 바꿔 그대로 돌려보낸다. */
    private Map<String, Object> readForm() {
        return readData(get(lesson.getId()));
    }

    private Lesson findLesson() {
        return em.find(Lesson.class, lesson.getId());
    }

    private Lesson findLastLesson() {
        return em.createQuery("select l from Lesson l order by l.id desc", Lesson.class)
                .setMaxResults(1)
                .getSingleResult();
    }

    private List<LessonChange> findChanges() {
        return em.createQuery("select c from LessonChange c order by c.id", LessonChange.class).getResultList();
    }
}
