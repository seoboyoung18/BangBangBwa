package com.backend.bangbangbwa.domain.meeting.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
public class MeetingScheduleUpdateRequest {

    @NotNull(message = "변경할 회의 일시는 필수입니다.")
    @Future(message = "변경할 회의 일시는 현재 시간 이후여야 합니다.")
    private LocalDateTime scheduledAt;
}
