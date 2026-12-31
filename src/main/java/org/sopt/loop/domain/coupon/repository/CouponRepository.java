package org.sopt.loop.domain.coupon.repository;

import org.sopt.loop.domain.coupon.entity.Coupon;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponRepository extends JpaRepository<Coupon, Long> {
    boolean existsByStudioId(Long studioId);
}
