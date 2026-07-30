package com.backend.bangbangbwa.domain.detection.dto;

import com.backend.bangbangbwa.domain.detection.entity.SessionCapture;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SessionCaptureResponse {

    private Long captureId;
    private Long sessionId;
    private String imageUrl;
    private LocalDateTime capturedAt;
    private List<DefectResponse> defects;

    public static SessionCaptureResponse from(SessionCapture capture) {
        List<DefectResponse> defects = capture.getDefects().stream()
                .map(DefectResponse::from)
                .toList();

        return new SessionCaptureResponse(
                capture.getId(),
                capture.getSession().getSessionId(),
                capture.getImageUrl(),
                capture.getCapturedAt(),
                defects
        );
    }
}
