package com.harvesterhub.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
    name = "agreement_versions",
    uniqueConstraints = @UniqueConstraint(name = "uk_agreement_version", columnNames = {"partnership_id", "version_no"})
)
public class AgreementVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id", nullable = false)
    private Partnership partnership;

    @Column(name = "version_no", nullable = false)
    private int versionNo;

    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @Column(name = "profit_terms_json", nullable = false, columnDefinition = "TEXT")
    private String profitTermsJson;

    @Column(name = "expense_terms_json", nullable = false, columnDefinition = "TEXT")
    private String expenseTermsJson;

    @Column(name = "settlement_rules", length = 1000)
    private String settlementRules;

    @Column(name = "approval_policy", nullable = false, length = 255)
    private String approvalPolicy = "ALL_OTHER_ACTIVE_PARTNERS";

    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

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
    public int getVersionNo() { return versionNo; }
    public void setVersionNo(int versionNo) { this.versionNo = versionNo; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getProfitTermsJson() { return profitTermsJson; }
    public void setProfitTermsJson(String profitTermsJson) { this.profitTermsJson = profitTermsJson; }
    public String getExpenseTermsJson() { return expenseTermsJson; }
    public void setExpenseTermsJson(String expenseTermsJson) { this.expenseTermsJson = expenseTermsJson; }
    public String getSettlementRules() { return settlementRules; }
    public void setSettlementRules(String settlementRules) { this.settlementRules = settlementRules; }
    public String getApprovalPolicy() { return approvalPolicy; }
    public void setApprovalPolicy(String approvalPolicy) { this.approvalPolicy = approvalPolicy; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
