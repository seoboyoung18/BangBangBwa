package com.backend.bangbangbwa.controller;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.common.response.ApiResponse;
import com.backend.bangbangbwa.domain.checklist.ChecklistService;
import com.backend.bangbangbwa.domain.checklist.dto.ChecklistItemCreateRequest;
import com.backend.bangbangbwa.domain.checklist.dto.ChecklistItemResponse;
import com.backend.bangbangbwa.domain.checklist.dto.ChecklistResponse;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/checklist")
public class ChecklistController {

    private final ChecklistService checklistService;

    @GetMapping("/{meetingId}")
    @Operation(
            summary = "체크리스트 조회",
            description = "회의 참여자가 해당 회의의 체크리스트와 항목을 조회합니다.",
            tags = "Checklist - Common"
    )
    public ResponseEntity<ApiResponse<ChecklistResponse>> getChecklist(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId
    ) {
        ChecklistResponse response = checklistService.getChecklist(
                extractUserId(jwt),
                meetingId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "체크리스트 조회가 완료되었습니다.",
                        response
                )
        );
    }

    @PostMapping("/{meetingId}/items")
    @Operation(
            summary = "체크리스트 항목 추가",
            description = "회의 참여자가 체크리스트 항목을 추가합니다.",
            tags = "Checklist - Common"
    )
    public ResponseEntity<ApiResponse<ChecklistItemResponse>> addChecklistItem(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable Long meetingId,
            @Valid @RequestBody ChecklistItemCreateRequest request
    ) {
        ChecklistItemResponse response =
                checklistService.addChecklistItem(
                        extractUserId(jwt),
                        meetingId,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.created(
                                "체크리스트 항목이 추가되었습니다.",
                                response
                        )
                );
    }

    private Long extractUserId(Jwt jwt) {
        try {
            return Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException exception) {
            throw new CustomException(ErrorCode.INVALID_ACCESS_TOKEN);
        }
    }
}
