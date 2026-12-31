package org.sopt.loop.domain.banner.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.banner.dto.BannerListResponse;
import org.sopt.loop.domain.banner.dto.BannerResponse;
import org.sopt.loop.domain.banner.entity.Banner;
import org.sopt.loop.domain.banner.repository.BannerQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class BannerService {
    private final BannerQueryRepository bannerQueryRepository;
    private final Clock clock;

    public BannerListResponse getBanners() {
        List<Banner> banners = bannerQueryRepository.findAllVisible(LocalDateTime.now(clock));
        return new BannerListResponse(banners.stream().map(BannerResponse::from).toList());
    }
}
