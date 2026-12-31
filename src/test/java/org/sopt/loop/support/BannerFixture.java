package org.sopt.loop.support;

import org.sopt.loop.domain.banner.entity.Banner;
import org.sopt.loop.domain.banner.entity.BannerType;
import org.sopt.loop.domain.coupon.entity.Coupon;

/** 적지 않으면 순서가 0이고 화면에 보이는 배너다. */
public class BannerFixture {
    private final BannerType type;
    private final Coupon coupon;
    private final String linkUrl;
    private int displayOrder;
    private boolean visible = true;

    private BannerFixture(BannerType type, Coupon coupon, String linkUrl) {
        this.type = type;
        this.coupon = coupon;
        this.linkUrl = linkUrl;
    }

    public static BannerFixture couponBanner(Coupon coupon) {
        return new BannerFixture(BannerType.COUPON, coupon, null);
    }

    public static BannerFixture adBanner() {
        return new BannerFixture(BannerType.AD, null, "https://ad.test/1");
    }

    public BannerFixture displayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
        return this;
    }

    public BannerFixture hidden() {
        this.visible = false;
        return this;
    }

    public Banner create() {
        return Banner.create(type, coupon, "https://image.test/banner.webp", linkUrl, displayOrder, visible);
    }
}
