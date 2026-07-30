package com.backend.bangbangbwa.domain.detection.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
public class SessionCaptureBatchCreateRequest {

    @NotEmpty(message = "저장할 캡처 정보가 최소 한 개 필요합니다.")
    @Valid
    private List<SessionCaptureCreateRequest> captures = new ArrayList<>();
}
