package com.backend.bangbangbwa.domain.meeting.repository;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MeetingRepository
        extends JpaRepository<Meeting, Long> {

    /**
     * 일정 변경 및 취소용 조회
     *
     * 로그인 사용자가 임차인 또는 공인중개사로 참여한 회의만 조회합니다.
     * 사용자 상세 정보는 가져오지 않습니다.
     */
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

    /**
     * 회의 확정용 조회
     *
     * 로그인 사용자가 해당 회의의 담당 공인중개사인 경우에만
     * 회의를 조회합니다.
     */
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

    /**
     * 회의 상세 조회
     *
     * 로그인 사용자가 참여한 회의만 조회하며,
     * 임차인과 공인중개사 정보도 함께 가져옵니다.
     */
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

    /**
     * 회의 목록 조회
     *
     * 로그인 사용자가 임차인 또는 공인중개사로 참여한
     * 삭제되지 않은 회의를 최신 생성 순으로 조회합니다.
     *
     * 목록 응답에 사용자 정보가 필요하므로
     * 임차인과 공인중개사를 함께 가져옵니다.
     */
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