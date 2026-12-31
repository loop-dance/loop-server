package org.sopt.loop.domain.banner.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import org.sopt.loop.domain.coupon.entity.Coupon;
import org.sopt.loop.global.entity.BaseTimeEntity;

/** 쿠폰 배너는 쿠폰이, 광고 배너는 linkUrl이 항상 있다(ck_banners_type). 쿠폰 배너에는 linkUrl이 없다. */
@Entity
@Table(name = "banners")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Banner extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BannerType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id")
    private @Nullable Coupon coupon;

    @Column(nullable = false, length = 2000)
    private String imageUrl;

    @Column(length = 2000)
    private @Nullable String linkUrl;

    @Column(nullable = false)
    private int displayOrder;

    @Column(nullable = false)
    private boolean visible;

    public static Banner create(
            BannerType type,
            @Nullable Coupon coupon,
            String imageUrl,
            @Nullable String linkUrl,
            int displayOrder,
            boolean visible) {
        Banner banner = new Banner();
        banner.type = type;
        banner.coupon = coupon;
        banner.imageUrl = imageUrl;
        banner.linkUrl = linkUrl;
        banner.displayOrder = displayOrder;
        banner.visible = visible;
        return banner;
    }
}
