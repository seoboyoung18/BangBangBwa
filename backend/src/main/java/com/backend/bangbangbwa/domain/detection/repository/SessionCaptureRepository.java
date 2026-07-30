package com.backend.bangbangbwa.domain.detection.repository;

import com.backend.bangbangbwa.domain.detection.entity.SessionCapture;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SessionCaptureRepository
        extends JpaRepository<SessionCapture, Long> {

    List<SessionCapture> findBySession_SessionIdOrderByCapturedAtDesc(
            Long sessionId
    );

    @EntityGraph(attributePaths = "defects")
    Optional<SessionCapture> findByIdAndSession_SessionId(
            Long captureId,
            Long sessionId
    );

    boolean existsByIdAndSession_SessionId(
            Long captureId,
            Long sessionId
    );
}
