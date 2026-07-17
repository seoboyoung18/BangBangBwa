package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.property.dto.PropertyCreateRequest;
import com.backend.bangbangbwa.domain.property.dto.PropertyDetailResponse;
import com.backend.bangbangbwa.domain.property.service.PropertyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/properties")
@Tag(name = "Property", description = "매물 관련 API")
public class PropertyController {

    private final PropertyService propertyService;

    /**
     * 매물 등록
     */
    @PostMapping
    @Operation(summary = "매물 등록", description = "중개사가 새 매물을 등록합니다")
    public ResponseEntity<ApiResponse<PropertyDetailResponse>>
    createProperty(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PropertyCreateRequest request
    ) {
        Long userId = extractUserId(jwt);

        PropertyDetailResponse response =
                propertyService.createProperty(
                        userId,
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(
                ApiResponse.created(
                        "매물 등록이 완료되었습니다.",
                        response
                )
        );
    }

    private Long extractUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
