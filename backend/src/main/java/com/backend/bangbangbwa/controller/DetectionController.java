package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.detection.DetectionService;
import com.backend.bangbangbwa.domain.detection.dto.SessionCaptureBatchCreateRequest;
import com.backend.bangbangbwa.domain.detection.dto.SessionCaptureResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/sessions/{sessionId}/captures")
@Tag(name = "Detection", description = "세션 캡처 및 하자 탐지 API")
public class DetectionController {

    private final DetectionService detectionService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "세션 캡처 저장",
            description = "세입자가 선택한 이미지와 탐지 결과를 저장합니다."
    )
    public ResponseEntity<ApiResponse<List<SessionCaptureResponse>>>
    createCaptures(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long sessionId,
            @RequestPart("images") List<MultipartFile> images,
            @Valid @RequestPart("metadata")
            SessionCaptureBatchCreateRequest request
    ) {
        List<SessionCaptureResponse> response =
                detectionService.createCaptures(
                        extractUserId(jwt),
                        sessionId,
                        images,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.created(
                        "세션 캡처를 저장했습니다.",
                        response
                )
        );
    }

    private Long extractUserId(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }

        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new CustomException(ErrorCode.INVALID_ACCESS_TOKEN);
        }
    }
}
