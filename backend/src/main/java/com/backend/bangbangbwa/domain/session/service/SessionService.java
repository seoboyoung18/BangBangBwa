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
import com.backend.bangbangbwa.domain.session.signaling.SignalingTokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SessionService {

    private final SessionRepository sessionRepository;
    private final MeetingRepository meetingRepository;
    private final SignalingTokenService signalingTokenService;
    private final SignalHandler signalHandler;

    @Value("${app.rtc.join-base-url}")
    private String joinBaseUrl;

    @Value("${app.rtc.signaling-url}")
    private String signalingUrl;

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
                .findByMeeting_Id(meetingId)
                .orElse(null);

        if (existingSession != null) {
            return SessionCreateResponse.from(
                    existingSession,
                    createJoinUrl(existingSession)
            );
        }

        RtcSession savedSession = sessionRepository.save(
                RtcSession.create(meeting, UUID.randomUUID().toString())
        );

        return SessionCreateResponse.from(
                savedSession,
                createJoinUrl(savedSession)
        );
    }

    @Transactional
    public SessionJoinResponse joinSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateMeetingParticipant(session.getMeeting(), currentUserId);

        if (session.isEnded()) {
            throw new IllegalStateException(
                    "이미 종료된 RTC 세션에는 입장할 수 없습니다."
            );
        }

        session.start();

        String signalingAccessToken = signalingTokenService.createToken(
                currentUserId,
                session.getRoomToken()
        );

        return SessionJoinResponse.from(
                session,
                createSignalingUrl(session, signalingAccessToken)
        );
    }

    public SessionLeaveResponse leaveSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateMeetingParticipant(session.getMeeting(), currentUserId);

        if (session.isEnded()) {
            throw new IllegalStateException("이미 종료된 RTC 세션입니다.");
        }

        signalHandler.closeConnection(
                session.getRoomToken(),
                currentUserId
        );

        return SessionLeaveResponse.builder()
                .sessionId(session.getSessionId())
                .status(session.getStatus())
                .leftAt(LocalDateTime.now())
                .build();
    }

    @Transactional
    public SessionEndResponse endSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = getSession(sessionId);

        validateEndPermission(session.getMeeting(), currentUserId);

        session.end();
        signalHandler.closeRoom(session.getRoomToken());

        return SessionEndResponse.from(session);
    }

    private RtcSession getSession(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new IllegalArgumentException("존재하지 않는 RTC 세션입니다.")
                );
    }

    private void validateMeetingParticipant(
            Meeting meeting,
            Long currentUserId
    ) {
        Long tenantId = meeting.getTenant().getId();
        Long agentId = meeting.getAgent().getId();

        if (!tenantId.equals(currentUserId)
                && !agentId.equals(currentUserId)) {
            throw new SecurityException(
                    "해당 RTC 세션에 접근할 권한이 없습니다."
            );
        }
    }

    private void validateEndPermission(
            Meeting meeting,
            Long currentUserId
    ) {
        validateMeetingParticipant(meeting, currentUserId);
    }

    private String createJoinUrl(RtcSession session) {
        return joinBaseUrl + "/" + session.getSessionId();
    }

    private String createSignalingUrl(
            RtcSession session,
            String signalingAccessToken
    ) {
        return UriComponentsBuilder
                .fromUriString(signalingUrl)
                .queryParam("roomToken", session.getRoomToken())
                .queryParam("accessToken", signalingAccessToken)
                .build()
                .encode()
                .toUriString();
    }
}
