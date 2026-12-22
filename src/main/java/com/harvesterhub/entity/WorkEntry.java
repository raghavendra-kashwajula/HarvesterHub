package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.entity.enums.WorkStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "work_entries")
public class WorkEntry {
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
    @JoinColumn(name = "farmer_id", nullable = false)
    private Farmer farmer;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(name = "village", length = 120)
    private String village;

    @Column(name = "crop_or_work_type", nullable = false, length = 120)
    private String cropOrWorkType;

    @Column(name = "land_area", nullable = false, precision = 12, scale = 2)
    private BigDecimal landArea;

    @Column(name = "area_unit", nullable = false, length = 30)
    private String areaUnit = "ACRE";

    @Column(name = "agreed_rate", nullable = false, precision = 19, scale = 2)
    private BigDecimal agreedRate;

    @Column(name = "calculated_charge", nullable = false, precision = 19, scale = 2)
    private BigDecimal calculatedCharge;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_employee_id")
    private Employee driverEmployee;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "helper_employee_id")
    private Employee helperEmployee;

    @Column(name = "operating_hours", precision = 10, scale = 2)
    private BigDecimal operatingHours;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_status", nullable = false, length = 30)
    private WorkStatus workStatus = WorkStatus.COMPLETED;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(name = "notes", length = 600)
    private String notes;

    @Column(name = "period_closed", nullable = false)
    private boolean periodClosed = false;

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

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public Machine getMachine() { return machine; }
    public void setMachine(Machine machine) { this.machine = machine; }
    public Farmer getFarmer() { return farmer; }
    public void setFarmer(Farmer farmer) { this.farmer = farmer; }
    public LocalDate getWorkDate() { return workDate; }
    public void setWorkDate(LocalDate workDate) { this.workDate = workDate; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public String getCropOrWorkType() { return cropOrWorkType; }
    public void setCropOrWorkType(String cropOrWorkType) { this.cropOrWorkType = cropOrWorkType; }
    public BigDecimal getLandArea() { return landArea; }
    public void setLandArea(BigDecimal landArea) { this.landArea = landArea; }
    public String getAreaUnit() { return areaUnit; }
    public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }
    public BigDecimal getAgreedRate() { return agreedRate; }
    public void setAgreedRate(BigDecimal agreedRate) { this.agreedRate = agreedRate; }
    public BigDecimal getCalculatedCharge() { return calculatedCharge; }
    public void setCalculatedCharge(BigDecimal calculatedCharge) { this.calculatedCharge = calculatedCharge; }
    public Employee getDriverEmployee() { return driverEmployee; }
    public void setDriverEmployee(Employee driverEmployee) { this.driverEmployee = driverEmployee; }
    public Employee getHelperEmployee() { return helperEmployee; }
    public void setHelperEmployee(Employee helperEmployee) { this.helperEmployee = helperEmployee; }
    public BigDecimal getOperatingHours() { return operatingHours; }
    public void setOperatingHours(BigDecimal operatingHours) { this.operatingHours = operatingHours; }
    public WorkStatus getWorkStatus() { return workStatus; }
    public void setWorkStatus(WorkStatus workStatus) { this.workStatus = workStatus; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isPeriodClosed() { return periodClosed; }
    public void setPeriodClosed(boolean periodClosed) { this.periodClosed = periodClosed; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
