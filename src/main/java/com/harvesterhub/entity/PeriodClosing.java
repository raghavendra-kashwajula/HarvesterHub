package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.ClosingStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "period_closings")
public class PeriodClosing {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id")
    private Partnership partnership;

    @Column(name = "period_label", nullable = false, length = 40)
    private String periodLabel;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "agreement_version_no")
    private Integer agreementVersionNo;

    @Column(name = "calculation_rule_version", nullable = false, length = 30)
    private String calculationRuleVersion = "V1.0";

    @Column(name = "total_income", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalIncome;

    @Column(name = "total_expenses", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalExpenses;

    @Column(name = "operating_profit", nullable = false, precision = 19, scale = 2)
    private BigDecimal operatingProfit;

    @Column(name = "cash_inflow", nullable = false, precision = 19, scale = 2)
    private BigDecimal cashInflow;

    @Column(name = "cash_outflow", nullable = false, precision = 19, scale = 2)
    private BigDecimal cashOutflow;

    @Column(name = "net_cash_flow", nullable = false, precision = 19, scale = 2)
    private BigDecimal netCashFlow;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ClosingStatus status = ClosingStatus.CLOSED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by_id", nullable = false)
    private User closedBy;

    @Column(name = "closed_at", nullable = false)
    private Instant closedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        if (this.closedAt == null) this.closedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public String getPeriodLabel() { return periodLabel; }
    public void setPeriodLabel(String periodLabel) { this.periodLabel = periodLabel; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public Integer getAgreementVersionNo() { return agreementVersionNo; }
    public void setAgreementVersionNo(Integer agreementVersionNo) { this.agreementVersionNo = agreementVersionNo; }
    public String getCalculationRuleVersion() { return calculationRuleVersion; }
    public void setCalculationRuleVersion(String calculationRuleVersion) { this.calculationRuleVersion = calculationRuleVersion; }
    public BigDecimal getTotalIncome() { return totalIncome; }
    public void setTotalIncome(BigDecimal totalIncome) { this.totalIncome = totalIncome; }
    public BigDecimal getTotalExpenses() { return totalExpenses; }
    public void setTotalExpenses(BigDecimal totalExpenses) { this.totalExpenses = totalExpenses; }
    public BigDecimal getOperatingProfit() { return operatingProfit; }
    public void setOperatingProfit(BigDecimal operatingProfit) { this.operatingProfit = operatingProfit; }
    public BigDecimal getCashInflow() { return cashInflow; }
    public void setCashInflow(BigDecimal cashInflow) { this.cashInflow = cashInflow; }
    public BigDecimal getCashOutflow() { return cashOutflow; }
    public void setCashOutflow(BigDecimal cashOutflow) { this.cashOutflow = cashOutflow; }
    public BigDecimal getNetCashFlow() { return netCashFlow; }
    public void setNetCashFlow(BigDecimal netCashFlow) { this.netCashFlow = netCashFlow; }
    public ClosingStatus getStatus() { return status; }
    public void setStatus(ClosingStatus status) { this.status = status; }
    public User getClosedBy() { return closedBy; }
    public void setClosedBy(User closedBy) { this.closedBy = closedBy; }
    public Instant getClosedAt() { return closedAt; }
    public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Long getVersion() { return version; }
}
