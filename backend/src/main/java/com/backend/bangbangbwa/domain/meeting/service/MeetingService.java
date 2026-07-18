package com.backend.bangbangbwa.domain.meeting.service;

import com.backend.bangbangbwa.common.exception.CustomException;
import com.backend.bangbangbwa.common.exception.ErrorCode;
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
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final UserRepository userRepository;

    @Transactional
    public MeetingResponse createMeetings(
            Long tenantId,
            Long propertyId,
            MeetingCreateRequest request
    ) {

        // 임차인 조회 -> jwt에서 뽑아낸 ID로 임차인이 실제로 있는지 확인하는 코드.
        User tenant = userRepository
                .findByIdAndDeletedAtIsNull(tenantId)
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );

        // 매물 조회 : 매물쪽 도메인과 연결필요.
//        Property property = propertyRepository
//                .findByIdAndDeletedAtIsNull(propertyId)
//                .orElseThrow(() ->
//                        new CustomException(
//                                ErrorCode.PROPERTY_NOT_FOUND
//                        )
//                );

        // 매물 등록자를 담당 중개사로 지정 -> 위의 코드와 비슷한 문제.
//        User agent = property.getRegistrant();
//
//        if (tenant.getId().equals(agent.getId())) {
//            throw new CustomException(
//                    ErrorCode.MEETING_SAME_PARTICIPANT
//            );
//        }

        // 요청한 회의 시간이 유효한지 검증.
        List<LocalDateTime> preferredTimes =
                request.getPreferredTimes();

        if (preferredTimes == null
                || preferredTimes.isEmpty()
                || preferredTimes.size() > 3) {
            throw new CustomException(
                    ErrorCode.INVALID_REQUEST
            );
        }

        // 희망 시간 중복 확인 : 각 요청 시간이 서로 달라야 함.
        if (new HashSet<>(preferredTimes).size()
                != preferredTimes.size()) {
            throw new CustomException(
                    ErrorCode.DUPLICATE_PREFERRED_TIME
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // 미래 시간 및 30분 단위 확인
        for (LocalDateTime preferredAt : preferredTimes) {
            if (preferredAt == null
                    || !preferredAt.isAfter(now)) {
                throw new CustomException(
                        ErrorCode.INVALID_MEETING_DATE
                );
            }

            boolean validMinute =
                    preferredAt.getMinute() == 0
                            || preferredAt.getMinute() == 30;

            boolean validSecond =
                    preferredAt.getSecond() == 0
                            && preferredAt.getNano() == 0;

            if (!validMinute || !validSecond) {
                throw new CustomException(
                        ErrorCode.INVALID_MEETING_TIME_SLOT
                );
            }
        }

        // 같은 임차인의 동일 매물 활성 요청 확인
        boolean activeMeetingExists =
                meetingRepository
                        .existsByPropertyIdAndTenant_IdAndStatusInAndDeletedAtIsNull(
                                propertyId,
                                tenantId,
                                List.of(
                                        MeetingStatus.REQUESTED,
                                        MeetingStatus.CONFIRMED
                                )
                        );

        if (activeMeetingExists) {
            throw new CustomException(
                    ErrorCode.MEETING_REQUEST_ALREADY_EXISTS
            );
        }

        // 리스트 순서를 1·2·3순위로 변환
        LocalDateTime preferredAt1 =
                preferredTimes.get(0);

        LocalDateTime preferredAt2 =
                preferredTimes.size() >= 2
                        ? preferredTimes.get(1)
                        : null;

        LocalDateTime preferredAt3 =
                preferredTimes.size() >= 3
                        ? preferredTimes.get(2)
                        : null;

        // 예약 요청 생성
        Meeting meeting = Meeting.builder()
                .propertyId(propertyId)
                .tenant(tenant)
//                .agent(agent) // 나중에 property 생기면 활성화.
                .preferredAt1(preferredAt1)
                .preferredAt2(preferredAt2)
                .preferredAt3(preferredAt3)
                .build();

        Meeting savedMeeting =
                meetingRepository.save(meeting);

        return MeetingResponse.from(savedMeeting);
    }

    @Transactional
    public MeetingResponse requestMeeting(
            Long tenantId,
            Long meetingId
    ) {
        User tenant = getActiveUser(tenantId);
        LocalDateTime requestedAt = LocalDateTime.now();

        Meeting meeting = meetingRepository
                .findAvailableMeetingForUpdate(
                        meetingId,
                        MeetingStatus.OPEN,
                        requestedAt
                )
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.MEETING_NOT_AVAILABLE
                        )
                );

        validateDifferentParticipants(
                tenant,
                meeting.getAgent()
        );

        meeting.request(
                tenant,
                requestedAt
        );

        return MeetingResponse.from(meeting);
    }

    @Transactional
    public MeetingResponse confirmMeeting(
            Long agentId,
            Long meetingId
    ) {
        Meeting meeting = getMeetingForAgent(
                meetingId,
                agentId
        );

        validateStatus(
                meeting,
                MeetingStatus.REQUESTED
        );

        meeting.confirm();

        return MeetingResponse.from(meeting);
    }

    @Transactional
    public MeetingResponse rejectMeeting(
            Long agentId,
            Long meetingId
    ) {
        Meeting meeting = getMeetingForAgent(
                meetingId,
                agentId
        );

        validateStatus(
                meeting,
                MeetingStatus.REQUESTED
        );

        meeting.reopen();

        return MeetingResponse.from(meeting);
    }

    @Transactional
    public MeetingResponse withdrawMeeting(
            Long tenantId,
            Long meetingId
    ) {
        Meeting meeting = meetingRepository
                .findByIdAndTenantId(
                        meetingId,
                        tenantId
                )
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.MEETING_NOT_FOUND
                        )
                );

        validateStatus(
                meeting,
                MeetingStatus.REQUESTED
        );

        meeting.reopen();

        return MeetingResponse.from(meeting);
    }

    @Transactional
    public MeetingResponse updateMeetingSchedule(
            Long userId,
            Long meetingId,
            MeetingScheduleUpdateRequest request
    ) {
        Meeting meeting = getAccessibleMeeting(
                meetingId,
                userId
        );

        validateStatus(
                meeting,
                MeetingStatus.CONFIRMED
        );

        boolean duplicated = meetingRepository
                .existsConflictingMeeting(
                        meeting.getId(),
                        meeting.getPropertyId(),
                        meeting.getAgent().getId(),
                        request.getScheduledAt(),
                        MeetingStatus.CANCELED
                );

        if (duplicated) {
            throw new CustomException(
                    ErrorCode.DUPLICATE_MEETING_SLOT
            );
        }

        meeting.changeSchedule(request.getScheduledAt());

        return MeetingResponse.from(meeting);
    }

    @Transactional
    public void cancelMeeting(
            Long userId,
            Long meetingId
    ) {
        Meeting meeting = getAccessibleMeeting(
                meetingId,
                userId
        );

        if (meeting.getStatus() == MeetingStatus.CANCELED) {
            throw new CustomException(
                    ErrorCode.MEETING_ALREADY_CANCELED
            );
        }

        if (meeting.getStatus() == MeetingStatus.REQUESTED) {
            throw new CustomException(
                    ErrorCode.INVALID_MEETING_STATUS
            );
        }

        validateCancellationDeadline(meeting);
        meeting.cancel();
    }

    public Page<MeetingResponse> getAvailableMeetings(
            Long propertyId,
            Pageable pageable
    ) {
        return meetingRepository
                .findAllAvailableByPropertyId(
                        propertyId,
                        MeetingStatus.OPEN,
                        LocalDateTime.now(),
                        pageable
                )
                .map(MeetingResponse::from);
    }

    public List<LocalDateTime> getUnavailableMeetingTimes(
            Long agentId,
            Long propertyId,
            LocalDateTime from,
            LocalDateTime to
    ) {
        getActiveUser(agentId);

        if (!from.isBefore(to) || from.plusDays(31).isBefore(to)) {
            throw new CustomException(
                    ErrorCode.INVALID_REQUEST
            );
        }

        return meetingRepository
                .findUnavailableTimesForAgentAndProperty(
                        propertyId,
                        agentId,
                        from,
                        to,
                        MeetingStatus.CANCELED
                );
    }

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

    public Page<MeetingResponse> getPropertyMeetingsForAgent(
            Long agentId,
            Long propertyId,
            Pageable pageable
    ) {
        getActiveUser(agentId);

        return meetingRepository
                .findAllByPropertyIdAndAgentId(
                        propertyId,
                        agentId,
                        pageable
                )
                .map(MeetingResponse::from);
    }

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

    private User getActiveUser(Long userId) {
        return userRepository
                .findByIdAndDeletedAtIsNull(userId)
                .orElseThrow(() ->
                        new CustomException(
                                ErrorCode.USER_NOT_FOUND
                        )
                );
    }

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

    private void validateStatus(
            Meeting meeting,
            MeetingStatus expectedStatus
    ) {
        if (meeting.getStatus() != expectedStatus) {
            throw new CustomException(
                    ErrorCode.INVALID_MEETING_STATUS
            );
        }
    }

    private void validateCancellationDeadline(
            Meeting meeting
    ) {
        LocalDateTime cancellationDeadline =
                meeting.getScheduledAt().minusHours(3);

        if (LocalDateTime.now().isAfter(cancellationDeadline)) {
            throw new CustomException(
                    ErrorCode.MEETING_CANCEL_DEADLINE_PASSED
            );
        }
    }
}
