package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.AllocationMode;
import com.harvesterhub.entity.enums.PayerType;
import com.harvesterhub.entity.enums.PaymentStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "expenses")
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id")
    private Machine machine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_entry_id")
    private WorkEntry workEntry;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id")
    private Partnership partnership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private ExpenseCategory category;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "description", nullable = false, length = 400)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actual_payer_user_id")
    private User actualPayerUser;

    @Enumerated(EnumType.STRING)
    @Column(name = "payer_type", nullable = false, length = 30)
    private PayerType payerType = PayerType.BUSINESS;

    @Enumerated(EnumType.STRING)
    @Column(name = "allocation_mode", nullable = false, length = 30)
    private AllocationMode allocationMode = AllocationMode.BUSINESS_ONLY;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(name = "paid_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "receipt_ref", length = 120)
    private String receiptRef;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_fuel_consumption_id", unique = true)
    private FuelConsumption sourceFuelConsumption;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_wage_entry_id", unique = true)
    private WageEntry sourceWageEntry;

    @Column(name = "notes", length = 500)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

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

    public BigDecimal getUnpaidAmount() {
        return amount.subtract(paidAmount).max(BigDecimal.ZERO);
    }

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public Machine getMachine() { return machine; }
    public void setMachine(Machine machine) { this.machine = machine; }
    public WorkEntry getWorkEntry() { return workEntry; }
    public void setWorkEntry(WorkEntry workEntry) { this.workEntry = workEntry; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public ExpenseCategory getCategory() { return category; }
    public void setCategory(ExpenseCategory category) { this.category = category; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public void setExpenseDate(LocalDate expenseDate) { this.expenseDate = expenseDate; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public User getActualPayerUser() { return actualPayerUser; }
    public void setActualPayerUser(User actualPayerUser) { this.actualPayerUser = actualPayerUser; }
    public PayerType getPayerType() { return payerType; }
    public void setPayerType(PayerType payerType) { this.payerType = payerType; }
    public AllocationMode getAllocationMode() { return allocationMode; }
    public void setAllocationMode(AllocationMode allocationMode) { this.allocationMode = allocationMode; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public void setPaidAmount(BigDecimal paidAmount) { this.paidAmount = paidAmount; }
    public String getReceiptRef() { return receiptRef; }
    public void setReceiptRef(String receiptRef) { this.receiptRef = receiptRef; }
    public FuelConsumption getSourceFuelConsumption() { return sourceFuelConsumption; }
    public void setSourceFuelConsumption(FuelConsumption sourceFuelConsumption) { this.sourceFuelConsumption = sourceFuelConsumption; }
    public WageEntry getSourceWageEntry() { return sourceWageEntry; }
    public void setSourceWageEntry(WageEntry sourceWageEntry) { this.sourceWageEntry = sourceWageEntry; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
