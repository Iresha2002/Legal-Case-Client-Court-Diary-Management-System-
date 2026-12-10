package com.legal.diary_backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

@Entity
@Table(name = "access_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccessRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_id", nullable = false)
    private LegalCase legalCase;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @Setter
    @Column(name = "requested_access", nullable = false, length = 60)
    private String requestedAccess;

    @Setter
    @Column(nullable = false)
    private String reason;

    @Setter
    @Column(nullable = false, length = 20)
    private String status = "Pending";

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    @Setter
    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Generated(event = EventType.INSERT)
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public AccessRequest(LegalCase legalCase, User requester, String requestedAccess, String reason) {
        this.legalCase = legalCase;
        this.requester = requester;
        this.requestedAccess = requestedAccess;
        this.reason = reason;
        this.status = "Pending";
    }
}
