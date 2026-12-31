package org.sopt.loop.domain.coupon.dto;

import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.coupon.entity.Coupon;

public record CouponResponse(
        Long id, String discountText, @Nullable String usageGuide, String couponUrl, boolean soldOut) {
    public static CouponResponse from(Coupon coupon) {
        return new CouponResponse(
                coupon.getId(),
                coupon.getDiscountText(),
                coupon.getUsageGuide(),
                coupon.getCouponUrl(),
                coupon.isSoldOut());
    }
}
