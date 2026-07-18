package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingCreateRequest;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingResponse;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingScheduleUpdateRequest;
import com.backend.bangbangbwa.domain.meeting.service.MeetingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@Tag(name = "Meeting", description = "회의 예약 관리 API")
public class MeetingController {

    private final MeetingService meetingService;


    //임차인이 특정 매물의 회의 요청을 보냄
    @PostMapping("/properties/{propertyId}/meetings")
    @Operation(summary = "회의 가능 시간 등록")
    public ResponseEntity<ApiResponse<MeetingResponse>> createMeetings(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long propertyId,
            @Valid @RequestBody MeetingCreateRequest request
    ) {
        MeetingResponse response =
                meetingService.createMeetings(
                        extractUserId(jwt),
                        propertyId,
                        request
                );

        return ResponseEntity.status(201)
                .body(
                        ApiResponse.created(
                                "회의 가능 시간이 등록되었습니다.",
                                response
                        )
                );
    }

    //해당 매물에 대해서 다른 임차인이 이미 회의를 확정한 시간대라면 신청 불가능하도록 함.
    @GetMapping("/properties/{propertyId}/meetings/unavailable-times")
    @Operation(summary = "매물별 회의 등록 불가능 시간 조회")
    public ResponseEntity<ApiResponse<List<LocalDateTime>>> getUnavailableMeetingTimes(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long propertyId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime from,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime to
    ) {
        List<LocalDateTime> response =
                meetingService.getUnavailableMeetingTimes(
                        extractUserId(jwt),
                        propertyId,
                        from,
                        to
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의 등록 불가능 시간 조회가 완료되었습니다.",
                        response
                )
        );
    }

    //중개사가 매물의 신청된 회의들을 볼 수 있음
    @GetMapping("/properties/{propertyId}/meetings/request")
    @Operation(summary = "매물별 예약 가능 회의 조회")
    public ResponseEntity<ApiResponse<Page<MeetingResponse>>> getRequestedMeetings(
            @PathVariable Long propertyId,
            @AuthenticationPrincipal Jwt jwt,
            Pageable pageable
    ) {
        Page<MeetingResponse> response =
                meetingService.getRequestedMeetings(
                        propertyId,
                        extractUserId(jwt),
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "예약 가능한 회의 목록 조회가 완료되었습니다.",
                        response
                )
        );
    }

    //중개사가 본인이 확정한 매물 회의를 조회 가능
    @GetMapping("/properties/{propertyId}/meetings")
    @Operation(summary = "공인중개사용 매물 회의 일정 조회")
    public ResponseEntity<ApiResponse<Page<MeetingResponse>>> getPropertyMeetingsForAgent(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long propertyId,
            Pageable pageable
    ) {
        Page<MeetingResponse> response =
                meetingService.getPropertyMeetingsForAgent(
                        extractUserId(jwt),
                        propertyId,
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "매물 회의 일정 조회가 완료되었습니다.",
                        response
                )
        );
    }

    //정책적인 회의가 필요함.
//    @PatchMapping("/meetings/{meetingId}/request")
//    @Operation(summary = "회의 예약 요청")
//    public ResponseEntity<ApiResponse<MeetingResponse>> requestMeeting(
//            @AuthenticationPrincipal Jwt jwt,
//            @PathVariable Long meetingId
//    ) {
//        MeetingResponse response =
//                meetingService.requestMeeting(
//                        extractUserId(jwt),
//                        meetingId
//                );
//
//        return ResponseEntity.ok(
//                ApiResponse.success(
//                        "회의 예약을 요청했습니다.",
//                        response
//                )
//        );
//    }

    //중개인이 임차인의 요청을 받아드림.
    @PatchMapping("/meetings/{meetingId}/confirm")
    @Operation(summary = "회의 예약 확정")
    public ResponseEntity<ApiResponse<MeetingResponse>> confirmMeeting(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId,
            @RequestParam int preferredRank
    ) {
        MeetingResponse response =
                meetingService.confirmMeeting(
                        extractUserId(jwt),
                        meetingId,
                        preferredRank
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의 예약이 확정되었습니다.",
                        response
                )
        );
    }

    //중개인이 임차인의 회의 예약을 거절 -> 어짜피 중개인이 회의 예약을 안받아주면 되므로 필요 없을 것 같음
//    @PatchMapping("/meetings/{meetingId}/reject")
//    @Operation(summary = "회의 예약 요청 거절")
//    public ResponseEntity<ApiResponse<MeetingResponse>> rejectMeeting(
//            @AuthenticationPrincipal Jwt jwt,
//            @PathVariable Long meetingId
//    ) {
//        MeetingResponse response =
//                meetingService.rejectMeeting(
//                        extractUserId(jwt),
//                        meetingId
//                );
//
//        return ResponseEntity.ok(
//                ApiResponse.success(
//                        "회의 예약 요청을 거절했습니다.",
//                        response
//                )
//        );
//    }

    //임차인이 확정된 회의의 취소를 요구
    @PatchMapping("/meetings/{meetingId}/withdraw")
    @Operation(summary = "회의 예약 요청 철회")
    public ResponseEntity<ApiResponse<MeetingResponse>> withdrawMeeting(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId
    ) {
        MeetingResponse response =
                meetingService.withdrawMeeting(
                        extractUserId(jwt),
                        meetingId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의 예약 요청을 철회했습니다.",
                        response
                )
        );
    }

    //확정된 회의 일정 변경에 대한 논의가 필요.
//    @PatchMapping("/meetings/{meetingId}/schedule")
//    @Operation(summary = "확정된 회의 일정 변경")
//    public ResponseEntity<ApiResponse<MeetingResponse>> updateMeetingSchedule(
//            @AuthenticationPrincipal Jwt jwt,
//            @PathVariable Long meetingId,
//            @Valid @RequestBody MeetingScheduleUpdateRequest request
//    ) {
//        MeetingResponse response =
//                meetingService.updateMeetingSchedule(
//                        extractUserId(jwt),
//                        meetingId,
//                        request
//                );
//
//        return ResponseEntity.ok(
//                ApiResponse.success(
//                        "회의 일정이 변경되었습니다.",
//                        response
//                )
//        );
//    }

    @DeleteMapping("/meetings/{meetingId}")
    @Operation(summary = "회의 취소")
    public ResponseEntity<ApiResponse<Void>> cancelMeeting(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId
    ) {
        meetingService.cancelMeeting(
                extractUserId(jwt),
                meetingId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의가 취소되었습니다."
                )
        );
    }

    @GetMapping("/meetings")
    @Operation(summary = "내 회의 목록 조회")
    public ResponseEntity<ApiResponse<Page<MeetingResponse>>> getMeetings(
            @AuthenticationPrincipal Jwt jwt,
            Pageable pageable
    ) {
        Page<MeetingResponse> response =
                meetingService.getMeetings(
                        extractUserId(jwt),
                        pageable
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의 목록 조회가 완료되었습니다.",
                        response
                )
        );
    }

    @GetMapping("/meetings/{meetingId}")
    @Operation(summary = "회의 상세 조회")
    public ResponseEntity<ApiResponse<MeetingResponse>> getMeetingDetail(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId
    ) {
        MeetingResponse response =
                meetingService.getMeetingDetail(
                        extractUserId(jwt),
                        meetingId
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "회의 상세 조회가 완료되었습니다.",
                        response
                )
        );
    }

    private Long extractUserId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
