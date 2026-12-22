package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.ApprovalDecision;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "approvals",
    uniqueConstraints = @UniqueConstraint(name = "uk_approval_req_user", columnNames = {"change_request_id", "approver_user_id"})
)
public class Approval {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "change_request_id", nullable = false)
    private PartnershipChangeRequest changeRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_user_id", nullable = false)
    private User approverUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, length = 30)
    private ApprovalDecision decision = ApprovalDecision.PENDING;

    @Column(name = "comment", length = 500)
    private String comment;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public PartnershipChangeRequest getChangeRequest() { return changeRequest; }
    public void setChangeRequest(PartnershipChangeRequest changeRequest) { this.changeRequest = changeRequest; }
    public User getApproverUser() { return approverUser; }
    public void setApproverUser(User approverUser) { this.approverUser = approverUser; }
    public ApprovalDecision getDecision() { return decision; }
    public void setDecision(ApprovalDecision decision) { this.decision = decision; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public Instant getDecidedAt() { return decidedAt; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
