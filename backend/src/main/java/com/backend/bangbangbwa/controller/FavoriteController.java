package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.favorite.service.FavoriteService;
import com.backend.bangbangbwa.domain.property.dto.PropertySummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/properties")
@Tag(name = "Favorite", description = "관심 매물(찜) API")
public class FavoriteController {

    private final FavoriteService favoriteService;

    @PostMapping("/{propertyId:\\d+}/favorite")
    @Operation(summary = "관심 매물 등록", description = "매물을 관심 매물(찜)로 등록합니다")
    public ResponseEntity<ApiResponse<Void>>
    addFavorite(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long propertyId
    ) {
        favoriteService.addFavorite(extractUserId(jwt), propertyId);

        return ResponseEntity.ok(
                ApiResponse.success("관심 매물로 등록되었습니다.")
        );
    }

    @DeleteMapping("/{propertyId:\\d+}/favorite")
    @Operation(summary = "관심 매물 해제", description = "관심 매물(찜)에서 해제합니다")
    public ResponseEntity<ApiResponse<Void>>
    removeFavorite(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long propertyId
    ) {
        favoriteService.removeFavorite(extractUserId(jwt), propertyId);

        return ResponseEntity.ok(
                ApiResponse.success("관심 매물에서 해제되었습니다.")
        );
    }

    @GetMapping("/favorites")
    @Operation(summary = "관심 매물 목록 조회", description = "로그인한 사용자의 관심 매물 목록을 조회합니다")
    public ResponseEntity<ApiResponse<Page<PropertySummaryResponse>>>
    getMyFavorites(
            @AuthenticationPrincipal Jwt jwt,
            @ParameterObject @PageableDefault(size = 20) Pageable pageable
    ) {
        Page<PropertySummaryResponse> response =
                favoriteService.getMyFavorites(extractUserId(jwt), pageable);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "관심 매물 목록 조회가 완료되었습니다.",
                        response
                )
        );
    }

    private Long extractUserId(Jwt jwt) {
        if (jwt == null) {
            throw new CustomException(ErrorCode.UNAUTHORIZED);
        }
        return Long.valueOf(jwt.getSubject());
    }
}
