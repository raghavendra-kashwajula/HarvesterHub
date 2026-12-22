package com.harvesterhub.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "partnership_members",
    uniqueConstraints = @UniqueConstraint(name = "uk_partnership_member", columnNames = {"partnership_id", "user_id"})
)
public class PartnershipMember {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id", nullable = false)
    private Partnership partnership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "member_role", nullable = false, length = 30)
    private String memberRole = "PARTNER";

    @Column(name = "profit_share_pct", nullable = false, precision = 7, scale = 4)
    private BigDecimal profitSharePct = BigDecimal.ZERO;

    @Column(name = "expense_share_pct", nullable = false, precision = 7, scale = 4)
    private BigDecimal expenseSharePct = BigDecimal.ZERO;

    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingBalance = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ACTIVE";

    @Column(name = "joined_at")
    private Instant joinedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getMemberRole() { return memberRole; }
    public void setMemberRole(String memberRole) { this.memberRole = memberRole; }
    public BigDecimal getProfitSharePct() { return profitSharePct; }
    public void setProfitSharePct(BigDecimal profitSharePct) { this.profitSharePct = profitSharePct; }
    public BigDecimal getExpenseSharePct() { return expenseSharePct; }
    public void setExpenseSharePct(BigDecimal expenseSharePct) { this.expenseSharePct = expenseSharePct; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public void setOpeningBalance(BigDecimal openingBalance) { this.openingBalance = openingBalance; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getJoinedAt() { return joinedAt; }
    public void setJoinedAt(Instant joinedAt) { this.joinedAt = joinedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
