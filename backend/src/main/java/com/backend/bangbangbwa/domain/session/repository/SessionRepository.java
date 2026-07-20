package com.backend.bangbangbwa.domain.session.repository;

import com.backend.bangbangbwa.domain.session.entity.RtcSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<RtcSession, Long> {

    Optional<RtcSession> findByMeeting_Id(Long meetingId);

    boolean existsByMeeting_Id(Long meetingId);

    @EntityGraph(attributePaths = {
            "meeting",
            "meeting.tenant",
            "meeting.agent"
    })
    Optional<RtcSession> findByRoomToken(String roomToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM RtcSession s
            JOIN FETCH s.meeting m
            JOIN FETCH m.tenant
            JOIN FETCH m.agent
            WHERE s.sessionId = :sessionId
            """)
    Optional<RtcSession> findByIdForUpdate(
            @Param("sessionId") Long sessionId
    );
}
