package com.backend.bangbangbwa.domain.session.repository;

import com.backend.bangbangbwa.domain.session.entity.RtcSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<RtcSession, Long> {

    Optional<RtcSession> findByMeeting_MeetingId(Long meetingId);

    boolean existsByMeeting_MeetingId(Long meetingId);

    Optional<RtcSession> findByRoomToken(String roomToken);
}
