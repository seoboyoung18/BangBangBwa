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
    public List<MeetingResponse> createMeetings(
            Long agentId,
            Long propertyId,
            MeetingCreateRequest request
    ) {
        User agent = getActiveUser(agentId);

        List<LocalDateTime> scheduledTimes =
                new LinkedHashSet<>(request.getScheduledTimes())
                        .stream()
                        .toList();

        if (scheduledTimes.size() != request.getScheduledTimes().size()) {
            throw new CustomException(
                    ErrorCode.DUPLICATE_MEETING_SLOT
            );
        }

        LocalDateTime now = LocalDateTime.now();

        Set<LocalDateTime> unavailableTimes = new HashSet<>(
                meetingRepository.findUnavailableTimes(
                        propertyId,
                        agentId,
                        scheduledTimes,
                        MeetingStatus.CANCELED
                )
        );

        List<Meeting> meetings = scheduledTimes.stream()
                .map(scheduledAt -> {
                    if (!scheduledAt.isAfter(now)) {
                        throw new CustomException(
                                ErrorCode.INVALID_MEETING_DATE
                        );
                    }

                    if (unavailableTimes.contains(scheduledAt)) {
                        throw new CustomException(
                                ErrorCode.DUPLICATE_MEETING_SLOT
                        );
                    }

                    return Meeting.builder()
                            .propertyId(propertyId)
                            .agent(agent)
                            .scheduledAt(scheduledAt)
                            .build();
                })
                .toList();

        return meetingRepository.saveAll(meetings)
                .stream()
                .map(MeetingResponse::from)
                .toList();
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
