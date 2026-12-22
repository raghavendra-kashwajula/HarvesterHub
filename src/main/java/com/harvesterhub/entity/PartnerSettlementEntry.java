package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.SettlementEntryType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "partner_settlement_entries")
public class PartnerSettlementEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id", nullable = false)
    private Partnership partnership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partner_user_id", nullable = false)
    private User partnerUser;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 40)
    private SettlementEntryType entryType;

    /**
     * Sign convention:
     * Positive (+) = business owes this partner (contribution, personal payment made, profit allocation).
     * Negative (-) = partner owes business / obligation reduced (expense allocation, distribution paid, reimbursement paid).
     */
    @Column(name = "amount_signed", nullable = false, precision = 19, scale = 2)
    private BigDecimal amountSigned;

    @Column(name = "source_type", length = 40)
    private String sourceType;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "description", nullable = false, length = 400)
    private String description;

    @Column(name = "agreement_version_no")
    private Integer agreementVersionNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public User getPartnerUser() { return partnerUser; }
    public void setPartnerUser(User partnerUser) { this.partnerUser = partnerUser; }
    public LocalDate getEntryDate() { return entryDate; }
    public void setEntryDate(LocalDate entryDate) { this.entryDate = entryDate; }
    public SettlementEntryType getEntryType() { return entryType; }
    public void setEntryType(SettlementEntryType entryType) { this.entryType = entryType; }
    public BigDecimal getAmountSigned() { return amountSigned; }
    public void setAmountSigned(BigDecimal amountSigned) { this.amountSigned = amountSigned; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getAgreementVersionNo() { return agreementVersionNo; }
    public void setAgreementVersionNo(Integer agreementVersionNo) { this.agreementVersionNo = agreementVersionNo; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
