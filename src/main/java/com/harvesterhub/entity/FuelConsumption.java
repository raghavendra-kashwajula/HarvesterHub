package com.harvesterhub.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "fuel_consumptions")
public class FuelConsumption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "work_entry_id")
    private WorkEntry workEntry;

    @Column(name = "consumption_date", nullable = false)
    private LocalDate consumptionDate;

    @Column(name = "quantity_litres", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityLitres;

    @Column(name = "unit_cost_applied", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCostApplied;

    @Column(name = "total_cost_recognized", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCostRecognized;

    @Column(name = "operating_hours", precision = 10, scale = 2)
    private BigDecimal operatingHours;

    @Column(name = "notes", length = 400)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_id", nullable = false)
    private User recordedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public Machine getMachine() { return machine; }
    public void setMachine(Machine machine) { this.machine = machine; }
    public WorkEntry getWorkEntry() { return workEntry; }
    public void setWorkEntry(WorkEntry workEntry) { this.workEntry = workEntry; }
    public LocalDate getConsumptionDate() { return consumptionDate; }
    public void setConsumptionDate(LocalDate consumptionDate) { this.consumptionDate = consumptionDate; }
    public BigDecimal getQuantityLitres() { return quantityLitres; }
    public void setQuantityLitres(BigDecimal quantityLitres) { this.quantityLitres = quantityLitres; }
    public BigDecimal getUnitCostApplied() { return unitCostApplied; }
    public void setUnitCostApplied(BigDecimal unitCostApplied) { this.unitCostApplied = unitCostApplied; }
    public BigDecimal getTotalCostRecognized() { return totalCostRecognized; }
    public void setTotalCostRecognized(BigDecimal totalCostRecognized) { this.totalCostRecognized = totalCostRecognized; }
    public BigDecimal getOperatingHours() { return operatingHours; }
    public void setOperatingHours(BigDecimal operatingHours) { this.operatingHours = operatingHours; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public User getRecordedBy() { return recordedBy; }
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
