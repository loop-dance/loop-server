package org.sopt.loop.domain.coupon.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.global.entity.BaseTimeEntity;

@Entity
@Table(name = "coupons")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Coupon extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "studio_id", nullable = false)
    private Studio studio;

    @Column(nullable = false, length = 100)
    private String discountText;

    @Column(length = 1000)
    private @Nullable String usageGuide;

    @Column(nullable = false, length = 2000)
    private String couponUrl;

    @Column(nullable = false)
    private boolean soldOut;

    public static Coupon create(
            Studio studio, String discountText, @Nullable String usageGuide, String couponUrl, boolean soldOut) {
        Coupon coupon = new Coupon();
        coupon.studio = studio;
        coupon.discountText = discountText;
        coupon.usageGuide = usageGuide;
        coupon.couponUrl = couponUrl;
        coupon.soldOut = soldOut;
        return coupon;
    }
}
