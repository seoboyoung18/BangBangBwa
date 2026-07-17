package com.backend.bangbangbwa.domain.meeting.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@NoArgsConstructor
public class MeetingCreateRequest {

    @NotEmpty(message = "회의 가능 시간은 한 개 이상이어야 합니다.")
    @Size(max = 100, message = "회의 가능 시간은 한 번에 최대 100개까지 등록할 수 있습니다.")
    private List<
            @Valid
            @NotNull(message = "회의 가능 시간은 null일 수 없습니다.")
            @Future(message = "회의 가능 시간은 현재 시간 이후여야 합니다.")
            LocalDateTime
            > scheduledTimes;
}
