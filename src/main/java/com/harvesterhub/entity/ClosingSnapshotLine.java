package com.harvesterhub.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "closing_snapshot_lines")
public class ClosingSnapshotLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "period_closing_id", nullable = false)
    private PeriodClosing periodClosing;

    @Column(name = "line_type", nullable = false, length = 40)
    private String lineType;

    @Column(name = "reference_label", nullable = false, length = 200)
    private String referenceLabel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_user_id")
    private User partnerUser;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "details", length = 500)
    private String details;

    public Long getId() { return id; }
    public PeriodClosing getPeriodClosing() { return periodClosing; }
    public void setPeriodClosing(PeriodClosing periodClosing) { this.periodClosing = periodClosing; }
    public String getLineType() { return lineType; }
    public void setLineType(String lineType) { this.lineType = lineType; }
    public String getReferenceLabel() { return referenceLabel; }
    public void setReferenceLabel(String referenceLabel) { this.referenceLabel = referenceLabel; }
    public User getPartnerUser() { return partnerUser; }
    public void setPartnerUser(User partnerUser) { this.partnerUser = partnerUser; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
