package com.backend.bangbangbwa.domain.session.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.meeting.entity.MeetingStatus;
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

    @Value("${app.rtc.join-base-url}")
    private String joinBaseUrl;

    @Value("${app.rtc.signaling-url}")
    private String signalingUrl;

    @Transactional
    public SessionCreateResponse createSession(
            Long meetingId,
            Long currentUserId
    ) {
        /*
         * Meeting 행에 비관적 락을 걸어 같은 Meeting에 대한
         * 동시 세션 생성 요청을 직렬화합니다.
         */
        Meeting meeting = meetingRepository
                .findAccessibleMeeting(meetingId, currentUserId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.MEETING_NOT_FOUND)
                );

        validateConfirmedMeeting(meeting);

        RtcSession existingSession = sessionRepository
                .findByMeeting_Id(meetingId)
                .orElse(null);

        // 같은 Meeting에 대한 재요청은 기존 세션을 반환합니다.
        if (existingSession != null) {
            if (existingSession.isEnded()) {
                throw new CustomException(ErrorCode.SESSION_ALREADY_ENDED);
            }

            return SessionCreateResponse.from(
                    existingSession,
                    createJoinUrl(existingSession)
            );
        }

        RtcSession savedSession = sessionRepository.save(
                RtcSession.create(
                        meeting,
                        UUID.randomUUID().toString()
                )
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
        RtcSession session = getSessionForUpdate(sessionId);
        Meeting meeting = session.getMeeting();

        validateParticipant(meeting, currentUserId);
        validateConfirmedMeeting(meeting);

        if (session.isEnded()) {
            throw new CustomException(ErrorCode.SESSION_ALREADY_ENDED);
        }

        session.start();

        return SessionJoinResponse.from(
                session,
                createSignalingUrl(session, currentUserId)
        );
    }

    public SessionLeaveResponse leaveSession(
            Long sessionId,
            Long currentUserId
    ) {
        RtcSession session = sessionRepository
                .findById(sessionId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.SESSION_NOT_FOUND)
                );

        validateParticipant(session.getMeeting(), currentUserId);

        if (session.isEnded()) {
            throw new CustomException(ErrorCode.SESSION_ALREADY_ENDED);
        }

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
        RtcSession session = getSessionForUpdate(sessionId);

        // 현재 정책: Meeting 참여자라면 세션 종료 가능
        validateParticipant(session.getMeeting(), currentUserId);

        session.end();
        signalHandler.closeRoom(session.getRoomToken());

        return SessionEndResponse.from(session);
    }

    private RtcSession getSessionForUpdate(Long sessionId) {
        return sessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(() ->
                        new CustomException(ErrorCode.SESSION_NOT_FOUND)
                );
    }

    private void validateParticipant(
            Meeting meeting,
            Long currentUserId
    ) {
        if (!meeting.isParticipant(currentUserId)) {
            throw new CustomException(ErrorCode.SESSION_ACCESS_DENIED);
        }
    }

    private void validateConfirmedMeeting(Meeting meeting) {
        if (meeting.getStatus() != MeetingStatus.CONFIRMED) {
            throw new CustomException(ErrorCode.INVALID_MEETING_STATUS);
        }
    }

    private String createSignalingUrl(
            RtcSession session,
            Long currentUserId
    ) {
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
