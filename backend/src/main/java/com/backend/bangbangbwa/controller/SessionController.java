package com.backend.bangbangbwa.domain.session.controller;

import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionCreateResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionEndResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionJoinResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionLeaveResponse;
import com.backend.bangbangbwa.domain.session.service.SessionService;
import com.backend.bangbangbwa.global.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class SessionController {

    private final SessionService sessionService;

    /**
     * RTC 세션 만들기
     */
    @PostMapping("/meetings/{meetingId}/session")
    public ResponseEntity<ApiResponse<SessionCreateResponse>> createSession(
            @PathVariable Long meetingId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        SessionCreateResponse response =
                sessionService.createSession(
                        meetingId,
                        userDetails.getUserId()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.created(
                                "RTC 세션이 생성되었습니다.",
                                response
                        )
                );
    }

    /**
     * RTC 세션 입장
     */
    @PostMapping("/sessions/{sessionId}/join")
    public ResponseEntity<ApiResponse<SessionJoinResponse>> joinSession(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        SessionJoinResponse response =
                sessionService.joinSession(
                        sessionId,
                        userDetails.getUserId()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "RTC 세션에 입장했습니다.",
                        response
                )
        );
    }

    /**
     * RTC 세션 퇴장
     */
    @PostMapping("/sessions/{sessionId}/leave")
    public ResponseEntity<ApiResponse<SessionLeaveResponse>> leaveSession(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        SessionLeaveResponse response =
                sessionService.leaveSession(
                        sessionId,
                        userDetails.getUserId()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "RTC 세션에서 퇴장했습니다.",
                        response
                )
        );
    }

    /**
     * RTC 세션 종료
     */
    @PatchMapping("/sessions/{sessionId}/end")
    public ResponseEntity<ApiResponse<SessionEndResponse>> endSession(
            @PathVariable Long sessionId,
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        SessionEndResponse response =
                sessionService.endSession(
                        sessionId,
                        userDetails.getUserId()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "RTC 세션이 종료되었습니다.",
                        response
                )
        );
    }
}
