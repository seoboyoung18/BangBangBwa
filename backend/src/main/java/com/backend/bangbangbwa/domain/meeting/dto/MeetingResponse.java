package com.backend.bangbangbwa.domain.meeting.dto;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.meeting.entity.MeetingStatus;

import java.time.LocalDateTime;

public record MeetingResponse(
        Long meetingId,
        Long propertyId,
        Long tenantId,
        String tenantNickname,
        Long agentId,
        String agentNickname,
        LocalDateTime requestedAt,
        LocalDateTime scheduledAt,
        MeetingStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {

    public static MeetingResponse from(Meeting meeting) {
        return new MeetingResponse(
                meeting.getId(),
                meeting.getPropertyId(),
                meeting.getTenant() != null ? meeting.getTenant().getId() : null,
                meeting.getTenant() != null ? meeting.getTenant().getNickname() : null,
                meeting.getAgent().getId(),
                meeting.getAgent().getNickname(),
                meeting.getRequestedAt(),
                meeting.getScheduledAt(),
                meeting.getStatus(),
                meeting.getCreatedAt(),
                meeting.getUpdatedAt()
        );
    }
}
