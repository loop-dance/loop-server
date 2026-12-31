package org.sopt.loop.domain.banner.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.sopt.loop.support.BannerFixture.adBanner;
import static org.sopt.loop.support.BannerFixture.couponBanner;
import static org.sopt.loop.support.LessonFixture.lesson;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sopt.loop.domain.banner.entity.Banner;
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.lesson.entity.Lesson;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.support.CouponFixture;
import org.sopt.loop.support.IntegrationTest;
import org.sopt.loop.support.RegionFixture;
import org.sopt.loop.support.StudioFixture;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class BannerApiTest extends IntegrationTest {
    private Studio studio;

    @BeforeEach
    void saveStudio() {
        studio = save(StudioFixture.studio(save(RegionFixture.region("마포구"))));
    }

    @Test
    void 비회원도_쿠폰과_광고_배너를_받는다() {
        // given
        Banner ad = save(adBanner().create());
        Banner coupon = save(couponBanner(saveAvailableCoupon()).create());

        // when
        MvcTestResult response = mvc.get().uri("/banners").exchange();

        // then
        assertData(
                response,
                200,
                """
                {"banners":[
                  {"id":%d,"type":"COUPON","imageUrl":"https://image.test/banner.webp","linkUrl":null},
                  {"id":%d,"type":"AD","imageUrl":"https://image.test/banner.webp","linkUrl":"https://ad.test/1"}]}
                """
                        .formatted(coupon.getId(), ad.getId()));
    }

    @Test
    void 쿠폰_배너를_먼저_두고_같은_종류는_정한_순서와_번호_순서로_준다() {
        // given
        Coupon coupon = saveAvailableCoupon();
        Banner adSecond = save(adBanner().displayOrder(1).create());
        Banner adFirst = save(adBanner().displayOrder(0).create());
        Banner couponFirst = save(couponBanner(coupon).displayOrder(8).create());
        Banner couponSecond = save(couponBanner(coupon).displayOrder(8).create());

        // when
        MvcTestResult response = mvc.get().uri("/banners").exchange();

        // then
        assertThat(idsOf(response, "banners"))
                .containsExactly(couponFirst.getId(), couponSecond.getId(), adFirst.getId(), adSecond.getId());
    }

    @Test
    void 숨긴_배너는_뺀다() {
        // given
        save(adBanner().hidden().create());
        save(couponBanner(saveAvailableCoupon()).hidden().create());

        // when
        MvcTestResult response = mvc.get().uri("/banners").exchange();

        // then
        assertThat(idsOf(response, "banners")).isEmpty();
    }

    /** Lesson.isCouponAvailable과 LessonConditions.isCouponAvailable의 답이 같은지도 함께 본다. */
    @Test
    void 쿠폰_배너는_그_쿠폰을_쓸_수_있는_수업이_있을_때만_준다() {
        // given
        List<Lesson> lessons =
                Stream.of(
                                lesson(studio).coupon(save(CouponFixture.coupon(studio))),
                                lesson(studio).coupon(save(CouponFixture.soldOutCoupon(studio))),
                                lesson(studio).coupon(save(CouponFixture.coupon(studio))).closed(),
                                lesson(studio).coupon(save(CouponFixture.coupon(studio))).canceled(),
                                lesson(studio).coupon(save(CouponFixture.coupon(studio))).startsAt(NOW))
                        .map(fixture -> save(fixture.create()))
                        .toList();
        List<Banner> banners = lessons.stream().map(lesson -> save(couponBanner(lesson.getCoupon()).create())).toList();

        // when
        MvcTestResult response = mvc.get().uri("/banners").exchange();

        // then
        assertThat(lessons)
                .extracting(lesson -> lesson.isCouponAvailable(NOW))
                .containsExactly(true, false, false, false, false);
        assertThat(idsOf(response, "banners")).containsExactly(banners.getFirst().getId());
    }

    private Coupon saveAvailableCoupon() {
        Coupon coupon = save(CouponFixture.coupon(studio));
        save(lesson(studio).coupon(coupon).create());
        return coupon;
    }
}
