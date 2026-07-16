package com.backend.bangbangbwa.domain.meeting.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingConfirmRequest;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingCreateRequest;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingResponse;
import com.backend.bangbangbwa.domain.meeting.dto.MeetingScheduleUpdateRequest;
import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.meeting.entity.MeetingStatus;
import com.backend.bangbangbwa.domain.meeting.repository.MeetingRepository;
import com.backend.bangbangbwa.domain.user.entity.User;
import com.backend.bangbangbwa.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;

    /**
     * 회의 예약 생성
     *
     * 로그인 사용자를 임차인으로 설정하고,
     * 요청으로 전달받은 agentId를 담당 공인중개사로 설정합니다.
     */
    @Transactional
    public MeetingResponse createMeeting(
            Long tenantId,
            MeetingCreateRequest request
    ) {
        User tenant = getActiveUser(tenantId);
        User agent = getActiveUser(request.agentId());

        validateDifferentParticipants(
                tenant,
                agent
        );

        Meeting meeting = Meeting.builder()
                .propertyId(request.propertyId())
                .tenant(tenant)
                .agent(agent)
                .requestedAt(request.requestedAt())
                .build();

        Meeting savedMeeting =
                meetingRepository.save(meeting);

        return MeetingResponse.from(savedMeeting);
    }

    /**
     * 회의 예약 확정
     *
     * 해당 회의의 담당 공인중개사만 확정할 수 있습니다.
     */
    @Transactional
    public MeetingResponse confirmMeeting(
            Long agentId,
            Long meetingId,
            MeetingConfirmRequest request
    ) {
        Meeting meeting =
                getMeetingForAgent(
                        meetingId,
                        agentId
                );

        if (meeting.getStatus() != MeetingStatus.REQUESTED) {
            throw new CustomException(
                    ErrorCode.INVALID_MEETING_STATUS
            );
        }

        meeting.confirm(
                request.scheduledAt()
        );

        return MeetingResponse.from(meeting);
    }

    /**
     * 확정된 회의 일정 변경
     *
     * 해당 회의의 임차인 또는 공인중개사만 변경할 수 있습니다.
     */
    @Transactional
    public MeetingResponse updateMeetingSchedule(
            Long userId,
            Long meetingId,
            MeetingScheduleUpdateRequest request
    ) {
        Meeting meeting =
                getAccessibleMeeting(
                        meetingId,
                        userId
                );

        if (meeting.getStatus() != MeetingStatus.CONFIRMED) {
            throw new CustomException(
                    ErrorCode.INVALID_MEETING_STATUS
            );
        }

        meeting.changeSchedule(
                request.scheduledAt()
        );

        return MeetingResponse.from(meeting);
    }

    /**
     * 회의 예약 취소
     *
     * 해당 회의의 임차인 또는 공인중개사만 취소할 수 있습니다.
     */
    @Transactional
    public void cancelMeeting(
            Long userId,
            Long meetingId
    ) {
        Meeting meeting =
                getAccessibleMeeting(
                        meetingId,
                        userId
                );

        if (meeting.getStatus() == MeetingStatus.CANCELED) {
            throw new CustomException(
                    ErrorCode.MEETING_ALREADY_CANCELED
            );
        }

        validateCancellationDeadline(meeting);


        meeting.cancel();
    }

    /**
     * 로그인 사용자의 회의 예약 목록 조회
     *
     * 임차인 또는 공인중개사로 참여 중인 회의를 조회합니다.
     */
    public Page<MeetingResponse> getMeetings(
            Long userId,
            Pageable pageable
    ) {
        getActiveUser(userId);

        return meetingRepository
                .findAllByParticipantId(
                        userId,
                        pageable
                )
                .map(MeetingResponse::from);
    }

    /**
     * 회의 예약 상세 조회
     *
     * 해당 회의의 임차인 또는 공인중개사만 조회할 수 있습니다.
     */
    public MeetingResponse getMeetingDetail(
            Long userId,
            Long meetingId
    ) {
        Meeting meeting = meetingRepository
                .findMeetingDetail(
                        meetingId,
                        userId
                )
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.MEETING_NOT_FOUND
                        )
                );

        return MeetingResponse.from(meeting);
    }

    /**
     * 일정 변경 및 취소를 위한 회의 조회
     *
     * JWT 사용자가 해당 회의의 임차인 또는
     * 공인중개사인 경우에만 조회됩니다.
     */
    private Meeting getAccessibleMeeting(
            Long meetingId,
            Long userId
    ) {
        return meetingRepository
                .findAccessibleMeeting(
                        meetingId,
                        userId
                )
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.MEETING_NOT_FOUND
                        )
                );
    }

    /**
     * 회의 확정을 위한 조회
     *
     * JWT 사용자가 담당 공인중개사인 경우에만 조회됩니다.
     */
    private Meeting getMeetingForAgent(
            Long meetingId,
            Long agentId
    ) {
        return meetingRepository
                .findByIdAndAgentId(
                        meetingId,
                        agentId
                )
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.MEETING_NOT_FOUND
                        )
                );
    }

    /**
     * 탈퇴하지 않은 사용자 조회
     */
    private User getActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

    /**
     * 임차인과 공인중개사가 같은 사용자인지 검사
     */
    private void validateDifferentParticipants(
            User tenant,
            User agent
    ) {
        if (tenant.getId().equals(agent.getId())) {
            throw new CustomException(
                    ErrorCode.MEETING_SAME_PARTICIPANT
            );
        }
    }

    /**
    *미팅 시간 3시간 전에는 취소 불가능 검증 코드
    */
     private void validateCancellationDeadline(
            Meeting meeting
    ) {
        LocalDateTime meetingTime =
                meeting.getScheduledAt() != null
                        ? meeting.getScheduledAt()
                        : meeting.getRequestedAt();

        LocalDateTime cancellationDeadline =
                meetingTime.minusHours(3);

        LocalDateTime now =
                LocalDateTime.now();

        if (now.isAfter(cancellationDeadline)) {
            throw new CustomException(
                    ErrorCode.MEETING_CANCEL_DEADLINE_PASSED
            );
        }
    }

}