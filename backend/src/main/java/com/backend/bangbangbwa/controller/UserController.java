package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.user.dto.UserResponse;
//import com.backend.bangbangbwa.domain.user.dto.UserUpdateRequest;
import com.backend.bangbangbwa.domain.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    /**
     * 내 정보 조회
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>>
    getMyInfo(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = extractUserId(jwt);

        UserResponse response =
                userService.getMyInfo(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "내 정보 조회가 완료되었습니다.",
                        response
                )
        );
    }

    /**
     * 내 정보 수정
     */
//    @PatchMapping("/me")
//    public ResponseEntity<ApiResponse<UserResponse>>
//    updateMyInfo(
//            @AuthenticationPrincipal Jwt jwt,
//            @Valid @RequestBody UserUpdateRequest request
//    ) {
//        Long userId = extractUserId(jwt);
//
//        UserResponse response =
//                userService.updateMyInfo(
//                        userId,
//                        request
//                );
//
//        return ResponseEntity.ok(
//                ApiResponse.success(
//                        "내 정보 수정이 완료되었습니다.",
//                        response
//                )
//        );
//    }

    /**
     * 회원 탈퇴
     */
    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>>
    deleteMyAccount(
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = extractUserId(jwt);

        userService.deleteMyAccount(userId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회원 탈퇴가 완료되었습니다."
                )
        );
    }

    private Long extractUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}