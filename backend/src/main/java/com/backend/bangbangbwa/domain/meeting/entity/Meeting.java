package com.backend.bangbangbwa.domain.meeting.entity;

import com.backend.bangbangbwa.domain.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "meeting")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Meeting {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meeting_id")
    private Long id;

    /*
     * 현재 Property 엔티티가 없어서 ID만 저장합니다.
     * 추후 Property 엔티티 구현 시 @ManyToOne으로 변경할 수 있습니다.
     */
    @Column(name = "property_id", nullable = false)
    private Long propertyId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private User tenant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agent_id", nullable = false)
    private User agent;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MeetingStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    private Meeting(
            Long propertyId,
            User tenant,
            User agent,
            LocalDateTime requestedAt
    ) {
        this.propertyId = propertyId;
        this.tenant = tenant;
        this.agent = agent;
        this.requestedAt = requestedAt;
        this.status = MeetingStatus.REQUESTED;
    }

    @PrePersist
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void confirm(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
        this.status = MeetingStatus.CONFIRMED;
    }

    public void changeSchedule(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public void cancel() {
        this.status = MeetingStatus.CANCELED;
    }

    public boolean isParticipant(Long userId) {
        return tenant.getId().equals(userId)
                || agent.getId().equals(userId);
    }

    public boolean isAgent(Long userId) {
        return agent.getId().equals(userId);
    }


}
