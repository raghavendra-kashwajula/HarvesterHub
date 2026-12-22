package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.FuelMovementType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "fuel_stock_movements")
public class FuelStockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "movement_date", nullable = false)
    private LocalDate movementDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private FuelMovementType movementType;

    @Column(name = "quantity_litres", nullable = false, precision = 12, scale = 3)
    private BigDecimal quantityLitres;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "value_delta", nullable = false, precision = 19, scale = 2)
    private BigDecimal valueDelta;

    @Column(name = "balance_litres", nullable = false, precision = 12, scale = 3)
    private BigDecimal balanceLitres;

    @Column(name = "balance_value", nullable = false, precision = 19, scale = 2)
    private BigDecimal balanceValue;

    @Column(name = "reference_type", length = 40)
    private String referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "notes", length = 400)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public LocalDate getMovementDate() { return movementDate; }
    public void setMovementDate(LocalDate movementDate) { this.movementDate = movementDate; }
    public FuelMovementType getMovementType() { return movementType; }
    public void setMovementType(FuelMovementType movementType) { this.movementType = movementType; }
    public BigDecimal getQuantityLitres() { return quantityLitres; }
    public void setQuantityLitres(BigDecimal quantityLitres) { this.quantityLitres = quantityLitres; }
    public BigDecimal getUnitCost() { return unitCost; }
    public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    public BigDecimal getValueDelta() { return valueDelta; }
    public void setValueDelta(BigDecimal valueDelta) { this.valueDelta = valueDelta; }
    public BigDecimal getBalanceLitres() { return balanceLitres; }
    public void setBalanceLitres(BigDecimal balanceLitres) { this.balanceLitres = balanceLitres; }
    public BigDecimal getBalanceValue() { return balanceValue; }
    public void setBalanceValue(BigDecimal balanceValue) { this.balanceValue = balanceValue; }
    public String getReferenceType() { return referenceType; }
    public void setReferenceType(String referenceType) { this.referenceType = referenceType; }
    public Long getReferenceId() { return referenceId; }
    public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
}
