package com.backend.bangbangbwa.domain.session.signaling;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.session.entity.RtcSession;
import com.backend.bangbangbwa.domain.session.repository.SessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SignalingAccessService {

    private final SessionRepository sessionRepository;

    public void validateAccess(String roomToken, Long userId) {
        RtcSession rtcSession = sessionRepository.findByRoomToken(roomToken)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 RTC 방입니다."));

        if (rtcSession.isEnded()) {
            throw new IllegalStateException("이미 종료된 RTC 세션입니다.");
        }

        Meeting meeting = rtcSession.getMeeting();
        Long tenantId = meeting.getTenant().getUserId();
        Long agentId = meeting.getAgent().getUserId();

        if (!tenantId.equals(userId) && !agentId.equals(userId)) {
            throw new SecurityException("해당 RTC 세션에 접근할 권한이 없습니다.");
        }
    }
}
