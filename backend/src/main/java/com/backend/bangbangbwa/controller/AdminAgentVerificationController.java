package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.agent.dto.AgentVerificationDetailResponse;
import com.backend.bangbangbwa.domain.agent.dto.AgentVerificationResponse;
import com.backend.bangbangbwa.domain.agent.dto.AgentVerificationReviewRequest;
import com.backend.bangbangbwa.domain.agent.entity.AgentVerificationStatus;
import com.backend.bangbangbwa.domain.agent.service.AgentVerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/agent-verifications")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminAgentVerificationController {

    private final AgentVerificationService agentVerificationService;

    @GetMapping
    public ApiResponse<Page<AgentVerificationResponse>> getAll(
            @RequestParam(required = false)
            AgentVerificationStatus status,
            Pageable pageable
    ) {
        return ApiResponse.success(
                "중개사 인증 요청 목록 조회에 성공했습니다.",
                agentVerificationService.getAll(status, pageable)
        );
    }

    @GetMapping("/{verificationId}")
    public ApiResponse<AgentVerificationDetailResponse> getDetail(
            @PathVariable Long verificationId
    ) {
        return ApiResponse.success(
                "중개사 인증 요청 상세 조회에 성공했습니다.",
                agentVerificationService.getDetail(verificationId)
        );
    }

    @PatchMapping("/{verificationId}/review")
    public ApiResponse<AgentVerificationResponse> review(
            @PathVariable Long verificationId,
            @Valid @RequestBody AgentVerificationReviewRequest request
    ) {
        return ApiResponse.success(
                "중개사 인증 요청 심사가 완료되었습니다.",
                agentVerificationService.review(
                        verificationId,
                        request.decision()
                )
        );
    }
}
