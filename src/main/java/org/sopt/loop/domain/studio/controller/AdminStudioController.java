package org.sopt.loop.domain.studio.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.sopt.loop.domain.studio.dto.AdminStudioDetailResponse;
import org.sopt.loop.domain.studio.dto.AdminStudioListResponse;
import org.sopt.loop.domain.studio.dto.CreateStudioRequest;
import org.sopt.loop.domain.studio.dto.CreateStudioResponse;
import org.sopt.loop.domain.studio.dto.SearchStudioRequest;
import org.sopt.loop.domain.studio.dto.UpdateStudioRequest;
import org.sopt.loop.domain.studio.service.AdminStudioService;
import org.sopt.loop.global.dto.PageParams;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AdminStudio", description = "운영자 학원 관리")
@RestController
@RequiredArgsConstructor
public class AdminStudioController {
    private final AdminStudioService adminStudioService;

    @Operation(summary = "운영자용 학원 목록", description = "최근에 등록한 순서다. keyword는 학원 이름의 일부다. page는 0부터다.")
    @GetMapping("/admin/studios")
    public AdminStudioListResponse getAdminStudios(
            @Valid @ParameterObject @ModelAttribute SearchStudioRequest request,
            @Valid @ParameterObject PageParams pageParams) {
        return adminStudioService.getAdminStudios(request, pageParams);
    }

    @Operation(summary = "수정할 학원 조회", description = "version은 수정 요청에 그대로 보낸다. STUDIO_NOT_FOUND")
    @GetMapping("/admin/studios/{studioId}")
    public AdminStudioDetailResponse getAdminStudio(@PathVariable Long studioId) {
        return adminStudioService.getAdminStudio(studioId);
    }

    @Operation(summary = "학원 등록", description = "REGION_NOT_FOUND, 같은 이름이 있으면 STUDIO_ALREADY_EXISTS")
    @PostMapping("/admin/studios")
    @ResponseStatus(HttpStatus.CREATED)
    public CreateStudioResponse createStudio(@RequestBody @Valid CreateStudioRequest request) {
        return adminStudioService.createStudio(request);
    }

    @Operation(
            summary = "학원 수정",
            description =
                    "STUDIO_NOT_FOUND, REGION_NOT_FOUND, 같은 이름이 있으면 STUDIO_ALREADY_EXISTS,"
                            + " 화면을 연 뒤 다른 사람이 먼저 고쳤으면 CONFLICT")
    @PutMapping("/admin/studios/{studioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStudio(@PathVariable Long studioId, @RequestBody @Valid UpdateStudioRequest request) {
        adminStudioService.updateStudio(studioId, request);
    }

    @Operation(summary = "학원 삭제", description = "STUDIO_NOT_FOUND, 수업(삭제한 수업 포함)이나 쿠폰이 있으면 STUDIO_IN_USE")
    @DeleteMapping("/admin/studios/{studioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudio(@PathVariable Long studioId) {
        adminStudioService.deleteStudio(studioId);
    }
}
