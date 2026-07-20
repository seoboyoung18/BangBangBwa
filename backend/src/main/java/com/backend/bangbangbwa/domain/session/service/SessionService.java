package com.backend.bangbangbwa.domain.session.service;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.meeting.repository.MeetingRepository;
import com.backend.bangbangbwa.domain.session.dto.SessionCreateResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionEndResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionJoinResponse;
import com.backend.bangbangbwa.domain.session.dto.SessionLeaveResponse;
import com.backend.bangbangbwa.domain.session.entity.RtcSession;
import com.backend.bangbangbwa.domain.session.repository.SessionRepository;
import com.backend.bangbangbwa.domain.session.signaling.SignalHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionService {

    private final SessionRepository sessionRepository;
    private final MeetingRepository meetingRepository;
    private final SignalHandler signalHandler;

    /**
     * 프론트엔드 RTC 페이지 주소
     *
     * 예:
     * http://localhost:5173/rtc
     */
    @Value("${app.rtc.join-base-url}")
    private String joinBaseUrl;

    /**
     * WebSocket 시그널링 서버 주소
     *
     * 예:
     * ws://localhost:8080/ws/signaling
     */
    @Value("${app.rtc.signaling-url}")
    private String signalingUrl;

    /**
     * RTC 세션 만들기
     *
     * POST /api/meetings/{meetingId}/session
     */
    @Transactional
    public SessionCreateResponse createSession(
            Long meetingId,
            Long currentUserId
    ) {
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 미팅입니다.")
                );

        validateMeetingParticipant(meeting, currentUserId);

        RtcSession existingSession = sessionRepository
                .findByMeeting_MeetingId(meetingId)
                .orElse(null);

        /*
         * 같은 미팅에 대해 세션 생성 API가 여러 번 호출되더라도
         * 기존 세션 정보를 반환합니다.
         */
        if (existingSession != null) {
            return SessionCreateResponse.from(
                    existingSession,
                    createJoinUrl(existingSession)
            );
        }

        String roomToken = UUID.randomUUID().toString();

        RtcSession rtcSession = RtcSession.create(
                meeting,
                roomToken
        );

        RtcSession savedSession = sessionRepository.save(rtcSession);

        return SessionCreateResponse.from(
                savedSession,
                createJoinUrl(savedSession)
        );
    }

    /**
     * RTC 세션 입장
     *
     * POST /api/sessions/{sessionId}/join
     */
    @Transactional
    public SessionJoinResponse joinSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateMeetingParticipant(
                session.getMeeting(),
                currentUserId
        );

        if (session.isEnded()) {
            throw new IllegalStateException(
                    "이미 종료된 RTC 세션에는 입장할 수 없습니다."
            );
        }

        /*
         * 최초 참여자가 입장하는 시점에 ACTIVE 상태로 변경하고
         * started_at을 기록합니다.
         */
        session.start();

        return SessionJoinResponse.from(
                session,
                createSignalingUrl(session, currentUserId)
        );
    }

    /**
     * RTC 세션 퇴장
     *
     * POST /api/sessions/{sessionId}/leave
     *
     * 현재 ERD에는 참여자별 입장/퇴장 상태가 없으므로
     * DB에는 별도의 변경사항을 저장하지 않습니다.
     *
     * 실제 WebSocket 연결 종료와 상대방 알림은
     * WebSocket Disconnect 이벤트에서 처리할 수 있습니다.
     */
    public SessionLeaveResponse leaveSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateMeetingParticipant(
                session.getMeeting(),
                currentUserId
        );

        if (session.isEnded()) {
            throw new IllegalStateException(
                    "이미 종료된 RTC 세션입니다."
            );
        }

        return SessionLeaveResponse.builder()
                .sessionId(session.getSessionId())
                .status(session.getStatus())
                .leftAt(LocalDateTime.now())
                .build();
    }

    /**
     * RTC 세션 종료
     *
     * PATCH /api/sessions/{sessionId}/end
     */
    @Transactional
    public SessionEndResponse endSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateEndPermission(
                session.getMeeting(),
                currentUserId
        );

        session.end();
        signalHandler.closeRoom(session.getRoomToken());

        /*
         * JPA 변경 감지로 UPDATE가 실행됩니다.
         *
         * 필요하다면 여기에서 리포트 생성 이벤트를 발행할 수 있습니다.
         *
         * applicationEventPublisher.publishEvent(
         *     new SessionEndedEvent(session.getSessionId())
         * );
         */

        return SessionEndResponse.from(session);
    }

    private RtcSession getSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "존재하지 않는 RTC 세션입니다."
                        )
                );
    }

    /**
     * 해당 미팅의 세입자 또는 공인중개사인지 확인합니다.
     */
    private void validateMeetingParticipant(
            Meeting meeting,
            Long currentUserId
    ) {
        Long tenantId = meeting.getTenant().getUserId();
        Long agentId = meeting.getAgent().getUserId();

        boolean isTenant = tenantId.equals(currentUserId);
        boolean isAgent = agentId.equals(currentUserId);

        if (!isTenant && !isAgent) {
            throw new SecurityException(
                    "해당 RTC 세션에 접근할 권한이 없습니다."
            );
        }
    }

    /**
     * 현재는 공인중개사만 전체 세션을 종료할 수 있도록 구성했습니다.
     *
     * 양쪽 모두 종료할 수 있게 하려면
     * validateMeetingParticipant()를 호출하면 됩니다.
     */
    private void validateEndPermission(
            Meeting meeting,
            Long currentUserId
    ) {
        validateMeetingParticipant(meeting, currentUserId);
    }

    private String createSignalingUrl(RtcSession session, Long currentUserId) {
        return signalingUrl
                + "?roomToken="
                + session.getRoomToken()
                + "&userId="
                + currentUserId;
    }

    private String createJoinUrl(RtcSession session) {
        return joinBaseUrl
                + "/"
                + session.getSessionId()
                + "?roomToken="
                + session.getRoomToken();
    }
}
