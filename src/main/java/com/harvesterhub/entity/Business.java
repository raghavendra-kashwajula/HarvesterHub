package com.harvesterhub.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "businesses")
public class Business {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 160)
    private String name;

    @Column(name = "registration_no", length = 80)
    private String registrationNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "village", length = 120)
    private String village;

    @Column(name = "district", length = 120)
    private String district;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "contact_phone", length = 30)
    private String contactPhone;

    @Column(name = "financial_year_start_month", nullable = false)
    private int financialYearStartMonth = 4;

    @Column(name = "fuel_accounting_mode", nullable = false, length = 30)
    private String fuelAccountingMode = "WEIGHTED_AVERAGE";

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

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
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRegistrationNo() { return registrationNo; }
    public void setRegistrationNo(String registrationNo) { this.registrationNo = registrationNo; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public String getVillage() { return village; }
    public void setVillage(String village) { this.village = village; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public int getFinancialYearStartMonth() { return financialYearStartMonth; }
    public void setFinancialYearStartMonth(int financialYearStartMonth) { this.financialYearStartMonth = financialYearStartMonth; }
    public String getFuelAccountingMode() { return fuelAccountingMode; }
    public void setFuelAccountingMode(String fuelAccountingMode) { this.fuelAccountingMode = fuelAccountingMode; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
