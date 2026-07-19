package com.backend.bangbangbwa.domain.session.entity;

import com.backend.bangbangbwa.domain.meeting.entity.Meeting;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(
        name = "\"session\"",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uq_session_meeting",
                        columnNames = "meeting_id"
                )
        }
)
public class RtcSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "session_id")
    private Long sessionId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "meeting_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_session_meeting")
    )
    private Meeting meeting;

    /**
     * WebSocket 시그널링 방을 구분하는 값입니다.
     * 외부 RTC 플랫폼 토큰이 아니라 UUID 기반 방 식별자로 사용합니다.
     */
    @Column(name = "room_token", length = 255)
    private String roomToken;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private SessionStatus status;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    private RtcSession(
            Meeting meeting,
            String roomToken,
            SessionStatus status
    ) {
        this.meeting = meeting;
        this.roomToken = roomToken;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public static RtcSession create(
            Meeting meeting,
            String roomToken
    ) {
        return new RtcSession(
                meeting,
                roomToken,
                SessionStatus.CREATED
        );
    }

    /**
     * 최초 입장 시에만 시작 시간을 기록합니다.
     */
    public void start() {
        if (this.status == SessionStatus.ENDED) {
            throw new IllegalStateException("종료된 RTC 세션은 시작할 수 없습니다.");
        }

        if (this.startedAt == null) {
            this.startedAt = LocalDateTime.now();
        }

        this.status = SessionStatus.ACTIVE;
    }

    /**
     * 이미 종료된 세션에 대해 다시 종료 요청이 들어오더라도
     * 동일한 결과를 반환하도록 멱등성을 보장합니다.
     */
    public void end() {
        if (this.status == SessionStatus.ENDED) {
            return;
        }

        this.status = SessionStatus.ENDED;
        this.endedAt = LocalDateTime.now();
    }

    public boolean isEnded() {
        return this.status == SessionStatus.ENDED;
    }
}
