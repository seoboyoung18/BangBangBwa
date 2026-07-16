package com.backend.bangbangbwa.domain.meeting.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;

public record MeetingCreateRequest(

        @NotNull(message = "매물 ID는 필수입니다.")
        @Positive(message = "매물 ID는 양수여야 합니다.")
        Long propertyId,

        @NotNull(message = "담당 공인중개사 ID는 필수입니다.")
        @Positive(message = "담당 공인중개사 ID는 양수여야 합니다.")
        Long agentId,

        @NotNull(message = "회의 희망 일시는 필수입니다.")
        @Future(message = "회의 희망 일시는 현재 시간 이후여야 합니다.")
        LocalDateTime requestedAt
) {
}