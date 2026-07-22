package com.backend.bangbangbwa.domain.meeting.repository;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import com.backend.bangbangbwa.domain.meeting.entity.MeetingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.id = :meetingId
              AND m.deletedAt IS NULL
              AND (
                    m.tenant.id = :userId
                    OR m.agent.id = :userId
                  )
            """)
    Optional<Meeting> findAccessibleMeeting(
            @Param("meetingId") Long meetingId,
            @Param("userId") Long userId
    );

    boolean existsByPropertyIdAndTenant_IdAndStatusInAndDeletedAtIsNull(
            Long propertyId,
            Long tenantId,
            Collection<MeetingStatus> statuses
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.id = :meetingId
              AND m.deletedAt IS NULL
              AND m.agent.id = :agentId
            """)
    Optional<Meeting> findByIdAndAgentId(
            @Param("meetingId") Long meetingId,
            @Param("agentId") Long agentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.id = :meetingId
              AND m.deletedAt IS NULL
              AND m.tenant.id = :tenantId
            """)
    Optional<Meeting> findByIdAndTenantId(
            @Param("meetingId") Long meetingId,
            @Param("tenantId") Long tenantId
    );

    @Query("""
            SELECT DISTINCT m.scheduledAt
            FROM Meeting m
            WHERE m.scheduledAt >= :from
              AND m.scheduledAt < :to
              AND m.status = :status
              AND m.deletedAt IS NULL
              AND m.agent.id = :agentId
            ORDER BY m.scheduledAt ASC
            """)
    List<LocalDateTime> findUnavailableTimesForAgentAndProperty(
            @Param("agentId") Long agentId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("status") MeetingStatus status
    );

    @EntityGraph(attributePaths = {
            "tenant",
            "agent"
    })
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.id = :meetingId
              AND m.deletedAt IS NULL
              AND (
                    m.tenant.id = :userId
                    OR m.agent.id = :userId
                  )
            """)
    Optional<Meeting> findMeetingDetail(
            @Param("meetingId") Long meetingId,
            @Param("userId") Long userId
    );

    @EntityGraph(attributePaths = {
            "tenant",
            "agent"
    })
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.propertyId = :propertyId
              AND m.status = :status
              AND m.deletedAt IS NULL
            """)
    Page<Meeting> findAllRequestedByPropertyId(
            @Param("propertyId") Long propertyId,
            @Param("status") MeetingStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "tenant",
            "agent"
    })
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.propertyId = :propertyId
              AND m.agent.id = :agentId
              AND m.status = :status
              AND m.deletedAt IS NULL
            """)
    Page<Meeting> findAllByPropertyIdAndAgentId(
            @Param("propertyId") Long propertyId,
            @Param("agentId") Long agentId,
            @Param("status") MeetingStatus status,
            Pageable pageable
    );

    boolean existsByAgent_IdAndScheduledAtAndStatusAndDeletedAtIsNull(
            Long agentId,
            LocalDateTime scheduledAt,
            MeetingStatus status
    );

    boolean existsByTenant_IdAndScheduledAtAndStatusAndDeletedAtIsNull(
            Long tenantId,
            LocalDateTime scheduledAt,
            MeetingStatus status
    );

    @EntityGraph(attributePaths = {
            "tenant",
            "agent"
    })
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.deletedAt IS NULL
              AND (
                    m.tenant.id = :userId
                    OR m.agent.id = :userId
                  )
            """)
    Page<Meeting> findAllByParticipantId(
            @Param("userId") Long userId,
            Pageable pageable
    );

    boolean existsByPropertyIdAndScheduledAtInAndStatusAndDeletedAtIsNull(
            Long propertyId,
            Collection<LocalDateTime> scheduledTimes,
            MeetingStatus status
    );
}
