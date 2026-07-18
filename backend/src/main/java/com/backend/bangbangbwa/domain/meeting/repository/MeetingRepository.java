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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT m
            FROM Meeting m
            WHERE m.id = :meetingId
              AND m.status = :status
              AND m.deletedAt IS NULL
              AND m.scheduledAt > :now
            """)
    Optional<Meeting> findAvailableMeetingForUpdate(
            @Param("meetingId") Long meetingId,
            @Param("status") MeetingStatus status,
            @Param("now") LocalDateTime now
    );

    @Query("""
            SELECT DISTINCT m.scheduledAt
            FROM Meeting m
            WHERE m.scheduledAt IN :scheduledTimes
              AND m.status <> :excludedStatus
              AND m.deletedAt IS NULL
              AND (
                    m.propertyId = :propertyId
                    OR m.agent.id = :agentId
                  )
            """)
    List<LocalDateTime> findUnavailableTimes(
            @Param("propertyId") Long propertyId,
            @Param("agentId") Long agentId,
            @Param("scheduledTimes") List<LocalDateTime> scheduledTimes,
            @Param("excludedStatus") MeetingStatus excludedStatus
    );

    @Query("""
            SELECT DISTINCT m.scheduledAt
            FROM Meeting m
            WHERE m.scheduledAt >= :from
              AND m.scheduledAt < :to
              AND m.status <> :excludedStatus
              AND m.deletedAt IS NULL
              AND (
                    m.propertyId = :propertyId
                    OR m.agent.id = :agentId
                  )
            ORDER BY m.scheduledAt ASC
            """)
    List<LocalDateTime> findUnavailableTimesForAgentAndProperty(
            @Param("propertyId") Long propertyId,
            @Param("agentId") Long agentId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("excludedStatus") MeetingStatus excludedStatus
    );

    @Query("""
            SELECT CASE WHEN COUNT(m) > 0 THEN true ELSE false END
            FROM Meeting m
            WHERE m.id <> :meetingId
              AND m.scheduledAt = :scheduledAt
              AND m.status <> :excludedStatus
              AND m.deletedAt IS NULL
              AND (
                    m.propertyId = :propertyId
                    OR m.agent.id = :agentId
                  )
            """)
    boolean existsConflictingMeeting(
            @Param("meetingId") Long meetingId,
            @Param("propertyId") Long propertyId,
            @Param("agentId") Long agentId,
            @Param("scheduledAt") LocalDateTime scheduledAt,
            @Param("excludedStatus") MeetingStatus excludedStatus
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
            ORDER BY m.createdAt ASC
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
              AND m.deletedAt IS NULL
            ORDER BY m.scheduledAt ASC
            """)
    Page<Meeting> findAllByPropertyIdAndAgentId(
            @Param("propertyId") Long propertyId,
            @Param("agentId") Long agentId,
            Pageable pageable
    );

    boolean existsByAgent_IdAndScheduledAtAndStatusAndDeletedAtIsNull(
            Long agentId,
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
            ORDER BY m.createdAt DESC
            """)
    Page<Meeting> findAllByParticipantId(
            @Param("userId") Long userId,
            Pageable pageable
    );
}
