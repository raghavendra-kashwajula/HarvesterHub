package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.ChangeRequestStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "partnership_change_requests")
public class PartnershipChangeRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id", nullable = false)
    private Partnership partnership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_id", nullable = false)
    private User requestedBy;

    @Column(name = "request_type", nullable = false, length = 50)
    private String requestType;

    @Column(name = "target_entity", nullable = false, length = 80)
    private String targetEntity;

    @Column(name = "target_record_id")
    private Long targetRecordId;

    @Column(name = "original_record_version")
    private Long originalRecordVersion;

    @Column(name = "proposed_summary", nullable = false, length = 400)
    private String proposedSummary;

    @Column(name = "proposed_payload_json", nullable = false, columnDefinition = "TEXT")
    private String proposedPayloadJson;

    @Column(name = "reason", nullable = false, length = 600)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ChangeRequestStatus status = ChangeRequestStatus.PENDING;

    @Column(name = "resolution_note", length = 500)
    private String resolutionNote;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public User getRequestedBy() { return requestedBy; }
    public void setRequestedBy(User requestedBy) { this.requestedBy = requestedBy; }
    public String getRequestType() { return requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }
    public String getTargetEntity() { return targetEntity; }
    public void setTargetEntity(String targetEntity) { this.targetEntity = targetEntity; }
    public Long getTargetRecordId() { return targetRecordId; }
    public void setTargetRecordId(Long targetRecordId) { this.targetRecordId = targetRecordId; }
    public Long getOriginalRecordVersion() { return originalRecordVersion; }
    public void setOriginalRecordVersion(Long originalRecordVersion) { this.originalRecordVersion = originalRecordVersion; }
    public String getProposedSummary() { return proposedSummary; }
    public void setProposedSummary(String proposedSummary) { this.proposedSummary = proposedSummary; }
    public String getProposedPayloadJson() { return proposedPayloadJson; }
    public void setProposedPayloadJson(String proposedPayloadJson) { this.proposedPayloadJson = proposedPayloadJson; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public ChangeRequestStatus getStatus() { return status; }
    public void setStatus(ChangeRequestStatus status) { this.status = status; }
    public String getResolutionNote() { return resolutionNote; }
    public void setResolutionNote(String resolutionNote) { this.resolutionNote = resolutionNote; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
