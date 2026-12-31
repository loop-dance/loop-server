package org.sopt.loop.domain.studio.controller;

import static java.util.Map.entry;
import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.LessonFixture.lesson;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.region.entity.Region;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class AdminStudioApiTest extends IntegrationTest {
    private Region region;
    private Studio studio;

    @BeforeEach
    void saveStudio() {
        region = save(RegionFixture.region("마포구"));
        studio = save(StudioFixture.studio(region));
    }

    @Test
    void 없는_지역으로_등록하거나_수정하면_404를_준다() {
        // when
        MvcTestResult created = create(Map.of("regionId", 999999));
        MvcTestResult updated = update(Map.of("regionId", 999999));

        // then
        assertError(created, 404, "REGION_NOT_FOUND");
        assertError(updated, 404, "REGION_NOT_FOUND");
    }

    @Test
    void 대소문자만_다른_이름이라도_이미_있으면_등록과_수정에_409를_준다() {
        // given
        save(Studio.create(region, "One Million", null, null, null));

        // when
        MvcTestResult created = create(Map.of("name", "One Million"));
        MvcTestResult updated = update(Map.of("name", "ONE MILLION"));

        // then
        assertError(created, 409, "STUDIO_ALREADY_EXISTS");
        assertError(updated, 409, "STUDIO_ALREADY_EXISTS");
        assertThat(countStudios()).isEqualTo(2);
    }

    @Test
    void 없는_학원을_보거나_고치거나_지우면_404를_준다() {
        // when
        MvcTestResult read = get(999999L);
        MvcTestResult updated = put(999999L, readForm());
        MvcTestResult deleted = delete(999999L);

        // then
        assertError(read, 404, "STUDIO_NOT_FOUND");
        assertError(updated, 404, "STUDIO_NOT_FOUND");
        assertError(deleted, 404, "STUDIO_NOT_FOUND");
    }

    @Nested
    class 학원_목록 {
        @Test
        void 학원_목록에_필요한_값을_모두_준다() {
            // when
            MvcTestResult response = getStudios("");

            // then
            assertData(
                    response,
                    200,
                    """
                    {"studios":[{"id":%d,"name":"마포구 학원","region":{"id":%d,"name":"마포구"},"address":null}],
                     "page":0,"size":20,"totalCount":1,"hasNext":false}
                    """
                            .formatted(studio.getId(), region.getId()));
        }

        @Test
        void 검색어가_이름에_들어_있는_학원만_띄어쓰기와_대소문자에_관계없이_준다() {
            // given
            Studio million = save(Studio.create(region, "One Million 성수", null, null, null));

            // when
            MvcTestResult english = getStudios("?keyword=eMILL");
            MvcTestResult korean = getStudios("?keyword=구 학");
            MvcTestResult percent = getStudios("?keyword={keyword}", "%");

            // then
            assertThat(idsOf(english, "studios")).containsExactly(million.getId());
            assertThat(english).bodyJson().extractingPath("$.data.totalCount").isEqualTo(1);
            assertThat(idsOf(korean, "studios")).containsExactly(studio.getId());
            assertThat(idsOf(percent, "studios")).isEmpty();
        }

        @Test
        void 최근에_등록한_순서로_주고_페이지를_넘기면_이어지는_학원을_준다() {
            // given
            Studio second = save(Studio.create(region, "가 학원", null, null, null));
            Studio third = save(Studio.create(region, "나 학원", null, null, null));

            // when
            MvcTestResult first = getStudios("?page=0&size=2");
            MvcTestResult last = getStudios("?page=1&size=2");

            // then
            assertThat(idsOf(first, "studios")).containsExactly(third.getId(), second.getId());
            assertThat(first).bodyJson().extractingPath("$.data.hasNext").isEqualTo(true);
            assertThat(idsOf(last, "studios")).containsExactly(studio.getId());
            assertThat(last).bodyJson().extractingPath("$.data.hasNext").isEqualTo(false);
            assertThat(last).bodyJson().extractingPath("$.data.totalCount").isEqualTo(3);
        }

        @Test
        void 학원이_늘어도_목록의_쿼리_수는_그대로다() {
            // given
            MvcTestResult before = getStudios("");
            save(StudioFixture.studio(save(RegionFixture.region("성동구"))));
            save(StudioFixture.studio(save(RegionFixture.region("송파구"))));

            // when
            MvcTestResult after = getStudios("");

            // then
            assertThat(queriesOf(after)).isEqualTo(queriesOf(before));
        }
    }

    @Nested
    class 학원_등록 {
        @Test
        void 학원을_등록하면_번호를_주고_보낸_값을_모두_저장한다() {
            // when
            MvcTestResult response =
                    create(
                            Map.ofEntries(
                                    entry("address", "서울 마포구 1"),
                                    entry("instagramUrl", "http://instagram.test/a"),
                                    entry("logoUrl", "https://image.test/a.webp")));

            // then
            Long id = jdbc.queryForObject("select max(id) from studios", Long.class);
            assertData(response, 201, "{\"id\":" + id + "}");
            assertData(
                    get(id),
                    200,
                    """
                    {"id":%d,"regionId":%d,"name":"새 학원","address":"서울 마포구 1",
                     "instagramUrl":"http://instagram.test/a","logoUrl":"https://image.test/a.webp","version":0}
                    """
                            .formatted(id, region.getId()));
        }

        @Test
        void 주소_형식이_틀리면_400을_준다() {
            // when
            MvcTestResult httpLogo = create(Map.of("logoUrl", "http://image.test/a.webp"));
            MvcTestResult script = create(Map.of("instagramUrl", "javascript:alert(1)"));

            // then
            assertError(httpLogo, 400, "INVALID_REQUEST");
            assertError(script, 400, "INVALID_REQUEST");
        }
    }

    @Nested
    class 학원_수정 {
        @Test
        void 수정하면_보낸_값으로_모두_바꾸고_빠진_값은_비운다() {
            // given
            Region seongsu = save(RegionFixture.region("성동구"));
            Map<String, Object> form = readForm();
            form.put("regionId", seongsu.getId());
            form.put("address", "서울 성동구 2");
            form.remove("logoUrl");

            // when
            MvcTestResult response = put(studio.getId(), form);

            // then
            assertThat(response).hasStatus(204);
            assertData(
                    get(studio.getId()),
                    200,
                    """
                    {"id":%d,"regionId":%d,"name":"마포구 학원","address":"서울 성동구 2",
                     "instagramUrl":null,"logoUrl":null,"version":1}
                    """
                            .formatted(studio.getId(), seongsu.getId()));
        }

        @Test
        void 화면을_연_뒤_다른_사람이_먼저_고쳤으면_409를_준다() {
            // given
            Map<String, Object> form = readForm();
            update(Map.of("address", "먼저 고친 주소"));
            form.put("address", "늦게 고친 주소");

            // when
            MvcTestResult response = put(studio.getId(), form);

            // then
            assertError(response, 409, "CONFLICT");
            assertThat(readForm()).containsEntry("address", "먼저 고친 주소");
        }
    }

    @Nested
    class 학원_삭제 {
        @Test
        void 쓰는_곳이_없는_학원을_지우면_없어진다() {
            // when
            MvcTestResult response = delete(studio.getId());

            // then
            assertThat(response).hasStatus(204);
            assertThat(countStudios()).isZero();
        }

        @Test
        void 수업이_있는_학원을_지우면_409를_주고_지우지_않는다() {
            // given
            save(lesson(studio).create());

            // when
            MvcTestResult response = delete(studio.getId());

            // then
            assertError(response, 409, "STUDIO_IN_USE");
            assertThat(countStudios()).isEqualTo(1);
        }

        @Test
        void 운영자가_지운_수업만_있는_학원도_지우면_409를_주고_지우지_않는다() {
            // given
            save(lesson(studio).deleted().create());

            // when
            MvcTestResult response = delete(studio.getId());

            // then
            assertError(response, 409, "STUDIO_IN_USE");
            assertThat(countStudios()).isEqualTo(1);
        }

        @Test
        void 쿠폰이_있는_학원을_지우면_409를_주고_지우지_않는다() {
            // given
            save(CouponFixture.coupon(studio));

            // when
            MvcTestResult response = delete(studio.getId());

            // then
            assertError(response, 409, "STUDIO_IN_USE");
            assertThat(countStudios()).isEqualTo(1);
        }
    }

    private MvcTestResult getStudios(String query, Object... values) {
        return mvc.get().uri("/admin/studios" + query, values).cookie(loginAdmin()).exchange();
    }

    private MvcTestResult get(Long studioId) {
        return mvc.get().uri("/admin/studios/" + studioId).cookie(loginAdmin()).exchange();
    }

    /** 꼭 필요한 값만 있는 등록 요청에 values를 더해 보낸다. */
    private MvcTestResult create(Map<String, Object> values) {
        var form = new HashMap<String, Object>();
        form.put("regionId", region.getId());
        form.put("name", "새 학원");
        form.putAll(values);
        return sendJson(HttpMethod.POST, "/admin/studios", form, loginAdmin());
    }

    /** 수정 화면을 열어 changes만 고치고 저장한다. */
    private MvcTestResult update(Map<String, Object> changes) {
        Map<String, Object> form = readForm();
        form.putAll(changes);
        return put(studio.getId(), form);
    }

    private MvcTestResult put(Long studioId, Map<String, Object> form) {
        return sendJson(HttpMethod.PUT, "/admin/studios/" + studioId, form, loginAdmin());
    }

    private MvcTestResult delete(Long studioId) {
        return mvc.delete().uri("/admin/studios/" + studioId).cookie(loginAdmin()).exchange();
    }

    /** 수정 화면이 받은 값. 고칠 것만 바꿔 그대로 돌려보낸다. */
    private Map<String, Object> readForm() {
        return readData(get(studio.getId()));
    }

    private long countStudios() {
        return jdbc.queryForObject("select count(*) from studios", Long.class);
    }
}
