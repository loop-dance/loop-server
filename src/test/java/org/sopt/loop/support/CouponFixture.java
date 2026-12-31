package org.sopt.loop.support;

import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.domain.studio.entity.Studio;

public class CouponFixture {
    public static Coupon coupon(Studio studio) {
        return Coupon.create(studio, "5,000원 할인", null, "https://coupon.test/1", false);
    }

    public static Coupon soldOutCoupon(Studio studio) {
        return Coupon.create(studio, "5,000원 할인", null, "https://coupon.test/1", true);
    }
}
