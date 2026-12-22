package com.harvesterhub.entity;

import com.harvesterhub.entity.enums.InvitationStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "partnership_invitations")
public class PartnershipInvitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "partnership_id", nullable = false)
    private Partnership partnership;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "token_hash", nullable = false, unique = true, length = 128)
    private String tokenHash;

    @Column(name = "intended_email", nullable = false, length = 160)
    private String intendedEmail;

    @Column(name = "proposed_profit_pct", nullable = false, precision = 7, scale = 4)
    private BigDecimal proposedProfitPct;

    @Column(name = "proposed_expense_pct", nullable = false, precision = 7, scale = 4)
    private BigDecimal proposedExpensePct;

    @Column(name = "proposed_terms", length = 1000)
    private String proposedTerms;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_by_id", nullable = false)
    private User invitedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "accepted_by_id")
    private User acceptedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public Long getId() { return id; }
    public Partnership getPartnership() { return partnership; }
    public void setPartnership(Partnership partnership) { this.partnership = partnership; }
    public Business getBusiness() { return business; }
    public void setBusiness(Business business) { this.business = business; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getIntendedEmail() { return intendedEmail; }
    public void setIntendedEmail(String intendedEmail) { this.intendedEmail = intendedEmail; }
    public BigDecimal getProposedProfitPct() { return proposedProfitPct; }
    public void setProposedProfitPct(BigDecimal proposedProfitPct) { this.proposedProfitPct = proposedProfitPct; }
    public BigDecimal getProposedExpensePct() { return proposedExpensePct; }
    public void setProposedExpensePct(BigDecimal proposedExpensePct) { this.proposedExpensePct = proposedExpensePct; }
    public String getProposedTerms() { return proposedTerms; }
    public void setProposedTerms(String proposedTerms) { this.proposedTerms = proposedTerms; }
    public InvitationStatus getStatus() { return status; }
    public void setStatus(InvitationStatus status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getRespondedAt() { return respondedAt; }
    public void setRespondedAt(Instant respondedAt) { this.respondedAt = respondedAt; }
    public User getInvitedBy() { return invitedBy; }
    public void setInvitedBy(User invitedBy) { this.invitedBy = invitedBy; }
    public User getAcceptedBy() { return acceptedBy; }
    public void setAcceptedBy(User acceptedBy) { this.acceptedBy = acceptedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
