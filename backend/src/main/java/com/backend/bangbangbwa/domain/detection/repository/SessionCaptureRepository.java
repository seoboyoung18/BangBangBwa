package com.backend.bangbangbwa.domain.detection.repository;

import com.backend.bangbangbwa.domain.detection.entity.SessionCapture;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SessionCaptureRepository
        extends JpaRepository<SessionCapture, Long> {

    List<SessionCapture> findBySession_SessionIdOrderByCapturedAtDesc(
            Long sessionId
    );

    boolean existsByIdAndSession_SessionId(
            Long captureId,
            Long sessionId
    );
}
