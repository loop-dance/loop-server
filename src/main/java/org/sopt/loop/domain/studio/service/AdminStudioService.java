package org.sopt.loop.domain.studio.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.coupon.repository.CouponRepository;
import org.sopt.loop.domain.lesson.repository.LessonRepository;
import org.sopt.loop.domain.region.entity.Region;
import org.sopt.loop.domain.region.error.RegionErrorCode;
import org.sopt.loop.domain.region.repository.RegionRepository;
import org.sopt.loop.domain.studio.dto.AdminStudioDetailResponse;
import org.sopt.loop.domain.studio.dto.AdminStudioListResponse;
import org.sopt.loop.domain.studio.dto.AdminStudioSummaryResponse;
import org.sopt.loop.domain.studio.dto.CreateStudioRequest;
import org.sopt.loop.domain.studio.dto.CreateStudioResponse;
import org.sopt.loop.domain.studio.dto.SearchStudioRequest;
import org.sopt.loop.domain.studio.dto.UpdateStudioRequest;
import org.sopt.loop.domain.studio.entity.Studio;
import org.sopt.loop.domain.studio.error.StudioErrorCode;
import org.sopt.loop.domain.studio.repository.StudioQueryRepository;
import org.sopt.loop.domain.studio.repository.StudioRepository;
import org.sopt.loop.global.dto.PageParams;
import org.sopt.loop.global.error.BusinessException;
import org.sopt.loop.global.error.CommonErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 운영자가 학원을 등록하고 고치고 지운다. */
@Service
@Transactional
@RequiredArgsConstructor
public class AdminStudioService {
    private final StudioRepository studioRepository;
    private final StudioQueryRepository studioQueryRepository;
    private final RegionRepository regionRepository;
    private final LessonRepository lessonRepository;
    private final CouponRepository couponRepository;

    public AdminStudioListResponse getAdminStudios(SearchStudioRequest request, PageParams pageParams) {
        List<AdminStudioSummaryResponse> studios =
                studioQueryRepository.findAllByRequest(request, pageParams.toPageable()).stream()
                        .map(AdminStudioSummaryResponse::from)
                        .toList();
        return AdminStudioListResponse.of(studios, pageParams, studioQueryRepository.countByRequest(request));
    }

    public AdminStudioDetailResponse getAdminStudio(Long studioId) {
        return AdminStudioDetailResponse.from(findStudio(studioId));
    }

    public CreateStudioResponse createStudio(CreateStudioRequest request) {
        Region region = findRegion(request.regionId());
        if (studioRepository.existsByNameIgnoreCase(request.name())) {
            throw new BusinessException(StudioErrorCode.STUDIO_ALREADY_EXISTS);
        }
        Studio studio =
                studioRepository.save(
                        Studio.create(
                                region, request.name(), request.address(), request.instagramUrl(), request.logoUrl()));
        return new CreateStudioResponse(studio.getId());
    }

    public void updateStudio(Long studioId, UpdateStudioRequest request) {
        Studio studio = findStudio(studioId);
        // @Version은 저장하는 순간에 겹친 것만 막는다. 오래 열어 둔 화면은 여기에서 막는다
        if (studio.getVersion() != request.version()) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        Region region = findRegion(request.regionId());
        if (studioRepository.existsByNameIgnoreCaseAndIdNot(request.name(), studioId)) {
            throw new BusinessException(StudioErrorCode.STUDIO_ALREADY_EXISTS);
        }
        studio.changeDetails(region, request.name(), request.address(), request.instagramUrl(), request.logoUrl());
    }

    /** 학원을 가리키는 테이블은 수업과 쿠폰이다. 삭제한 수업도 행이 남아 있어 학원을 가리킨다. 쿠폰은 배너가 쓰고 있을 수 있어 함께 지우지 않고 거절한다. */
    public void deleteStudio(Long studioId) {
        Studio studio = findStudio(studioId);
        if (lessonRepository.existsByStudioId(studioId) || couponRepository.existsByStudioId(studioId)) {
            throw new BusinessException(StudioErrorCode.STUDIO_IN_USE);
        }
        studioRepository.delete(studio);
    }

    private Studio findStudio(Long studioId) {
        return studioRepository
                .findById(studioId)
                .orElseThrow(() -> new BusinessException(StudioErrorCode.STUDIO_NOT_FOUND));
    }

    private Region findRegion(Long regionId) {
        return regionRepository
                .findById(regionId)
                .orElseThrow(() -> new BusinessException(RegionErrorCode.REGION_NOT_FOUND));
    }
}
