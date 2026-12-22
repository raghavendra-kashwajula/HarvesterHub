package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.AgreementVersion;
import com.harvesterhub.entity.Approval;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipChangeRequest;
import com.harvesterhub.entity.PartnershipInvitation;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.ApprovalDecision;
import com.harvesterhub.entity.enums.ChangeRequestStatus;
import com.harvesterhub.entity.enums.InvitationStatus;
import com.harvesterhub.entity.enums.PartnershipStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.repository.AgreementVersionRepository;
import com.harvesterhub.repository.ApprovalRepository;
import com.harvesterhub.repository.PartnershipChangeRequestRepository;
import com.harvesterhub.repository.PartnershipInvitationRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

/**
 * Manages Partnerships, the secure Partnership Vault (token-hashed invitations),
 * immutable AgreementVersions, ChangeRequests, and independent Approval workflows.
 */
@Service
public class PartnershipService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    @Value("${harvesterhub.invitation.expiry-hours:168}")
    private int inviteExpiryHours;

    private final PartnershipRepository partnershipRepository;
    private final PartnershipMemberRepository memberRepository;
    private final AgreementVersionRepository agreementVersionRepository;
    private final PartnershipInvitationRepository invitationRepository;
    private final PartnershipChangeRequestRepository changeRequestRepository;
    private final ApprovalRepository approvalRepository;
    private final UserRepository userRepository;
    private final AccountService accountService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public PartnershipService(PartnershipRepository partnershipRepository,
                              PartnershipMemberRepository memberRepository,
                              AgreementVersionRepository agreementVersionRepository,
                              PartnershipInvitationRepository invitationRepository,
                              PartnershipChangeRequestRepository changeRequestRepository,
                              ApprovalRepository approvalRepository,
                              UserRepository userRepository,
                              AccountService accountService,
                              NotificationService notificationService,
                              AuditService auditService) {
        this.partnershipRepository = partnershipRepository;
        this.memberRepository = memberRepository;
        this.agreementVersionRepository = agreementVersionRepository;
        this.invitationRepository = invitationRepository;
        this.changeRequestRepository = changeRequestRepository;
        this.approvalRepository = approvalRepository;
        this.userRepository = userRepository;
        this.accountService = accountService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public record CreatedInvitation(PartnershipInvitation invitation, String rawToken) {}

    @Transactional
    public Partnership createPartnership(Business business, User owner, String name,
                                         BigDecimal leadProfitPct, BigDecimal leadExpensePct,
                                         LocalDate effectiveDate, String settlementNote) {
        validatePctRange(leadProfitPct, "Lead profit share");
        validatePctRange(leadExpensePct, "Lead expense share");

        Partnership p = new Partnership();
        p.setBusiness(business);
        p.setName(name.trim());
        p.setStatus(PartnershipStatus.PENDING_ACCEPTANCE);
        p.setAgreementDate(LocalDate.now());
        p.setEffectiveDate(effectiveDate != null ? effectiveDate : LocalDate.now());
        p.setSettlementNote(settlementNote);
        p.setCurrentVersionNo(1);
        p.setCreatedBy(owner);
        Partnership saved = partnershipRepository.save(p);

        PartnershipMember lead = new PartnershipMember();
        lead.setPartnership(saved);
        lead.setUser(owner);
        lead.setMemberRole("LEAD_OWNER");
        lead.setProfitSharePct(leadProfitPct);
        lead.setExpenseSharePct(leadExpensePct);
        lead.setOpeningBalance(BigDecimal.ZERO);
        lead.setStatus("ACTIVE");
        lead.setJoinedAt(Instant.now());
        memberRepository.save(lead);

        saveAgreementVersion(saved, owner, 1,
                "Initial partnership agreement proposed by " + owner.getFullName(),
                "{\"" + owner.getEmail() + "\":" + leadProfitPct.toPlainString() + "}",
                "{\"" + owner.getEmail() + "\":" + leadExpensePct.toPlainString() + "}",
                settlementNote, "ALL_OTHER_ACTIVE_PARTNERS", saved.getEffectiveDate(), "ACTIVE");

        auditService.record(business.getId(), owner, "PARTNERSHIP_CREATED", "Partnership", saved.getId(),
                "Created partnership agreement", "name=" + saved.getName() + ", leadProfit=" + leadProfitPct + "%");
        return saved;
    }

    /**
     * Generates a cryptographically secure, unpredictable one-time invitation token.
     * Stores only the SHA-256 hash in the database; returns the raw token ONCE for sharing.
     */
    @Transactional
    public CreatedInvitation createInvitation(Partnership partnership, User inviter,
                                              String intendedEmail, BigDecimal proposedProfitPct,
                                              BigDecimal proposedExpensePct, String proposedTerms) {
        String email = intendedEmail == null ? "" : intendedEmail.trim().toLowerCase();
        if (email.isBlank() || !email.contains("@")) {
            throw new BusinessRuleException("Please provide a valid partner email address.");
        }
        validatePctRange(proposedProfitPct, "Proposed profit share");
        validatePctRange(proposedExpensePct, "Proposed expense share");

        // Ensure total proposed shares will not exceed 100%
        BigDecimal currentProfitSum = memberRepository.findByPartnershipIdAndStatus(partnership.getId(), "ACTIVE")
                .stream().map(PartnershipMember::getProfitSharePct).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (currentProfitSum.add(proposedProfitPct).compareTo(HUNDRED) > 0) {
            throw new BusinessRuleException("Proposed profit share pushes total above 100% (currently allocated: "
                    + currentProfitSum.stripTrailingZeros().toPlainString() + "%).");
        }
        BigDecimal currentExpenseSum = memberRepository.findByPartnershipIdAndStatus(partnership.getId(), "ACTIVE")
                .stream().map(PartnershipMember::getExpenseSharePct).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (currentExpenseSum.add(proposedExpensePct).compareTo(HUNDRED) > 0) {
            throw new BusinessRuleException("Proposed expense share pushes total above 100% (currently allocated: "
                    + currentExpenseSum.stripTrailingZeros().toPlainString() + "%).");
        }

        byte[] tokenBytes = new byte[32];
        SECURE_RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        String tokenHash = sha256Hex(rawToken);

        PartnershipInvitation inv = new PartnershipInvitation();
        inv.setPartnership(partnership);
        inv.setBusiness(partnership.getBusiness());
        inv.setTokenHash(tokenHash);
        inv.setIntendedEmail(email);
        inv.setProposedProfitPct(proposedProfitPct);
        inv.setProposedExpensePct(proposedExpensePct);
        inv.setProposedTerms(proposedTerms);
        inv.setStatus(InvitationStatus.PENDING);
        inv.setExpiresAt(Instant.now().plus(inviteExpiryHours, ChronoUnit.HOURS));
        inv.setInvitedBy(inviter);
        PartnershipInvitation saved = invitationRepository.save(inv);

        // Notify intended recipient in-app if they already have an account
        userRepository.findByEmailIgnoreCase(email).ifPresent(target ->
                notificationService.send(target, partnership.getBusiness().getId(),
                        "INVITATION", "Partnership invitation: " + partnership.getName(),
                        inviter.getFullName() + " invited you (" + proposedProfitPct.stripTrailingZeros().toPlainString()
                                + "% profit / " + proposedExpensePct.stripTrailingZeros().toPlainString()
                                + "% expense). Review in Partnership Vault.",
                        "/vault"));

        auditService.record(partnership.getBusiness().getId(), inviter, "INVITATION_CREATED",
                "PartnershipInvitation", saved.getId(),
                "Issued Partnership Vault invitation",
                "intendedEmail=" + email + ", profitPct=" + proposedProfitPct + ", expensePct=" + proposedExpensePct);
        return new CreatedInvitation(saved, rawToken);
    }

    public PartnershipInvitation findValidInvitationByToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResourceNotFoundException("Invitation link is invalid.");
        }
        String hash = sha256Hex(rawToken.trim());
        PartnershipInvitation inv = invitationRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResourceNotFoundException("Invitation token not found or invalid."));
        if (inv.getStatus() == InvitationStatus.PENDING && inv.isExpired()) {
            inv.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(inv);
        }
        return inv;
    }

    @Transactional
    public void respondToInvitation(String rawToken, User responder, boolean accept) {
        PartnershipInvitation inv = findValidInvitationByToken(rawToken);
        if (inv.getStatus() != InvitationStatus.PENDING) {
            throw new BusinessRuleException("This invitation is no longer active (status: " + inv.getStatus() + ").");
        }
        if (inv.isExpired()) {
            inv.setStatus(InvitationStatus.EXPIRED);
            invitationRepository.save(inv);
            throw new BusinessRuleException("This invitation has expired.");
        }
        // Strict recipient binding!
        if (!inv.getIntendedEmail().equalsIgnoreCase(responder.getEmail())) {
            throw new AccessDeniedException("This invitation is bound to a different recipient email address.");
        }

        inv.setRespondedAt(Instant.now());
        inv.setAcceptedBy(responder);

        Partnership p = inv.getPartnership();
        if (!accept) {
            inv.setStatus(InvitationStatus.REJECTED);
            invitationRepository.save(inv);
            notificationService.send(inv.getInvitedBy(), p.getBusiness().getId(),
                    "INVITATION", "Invitation declined",
                    responder.getFullName() + " declined the invitation to " + p.getName() + ".",
                    "/partnerships/" + p.getId());
            auditService.record(p.getBusiness().getId(), responder, "INVITATION_REJECTED",
                    "PartnershipInvitation", inv.getId(), "Recipient rejected invitation", "email=" + responder.getEmail());
            return;
        }

        inv.setStatus(InvitationStatus.ACCEPTED);
        invitationRepository.save(inv);

        // Grant PARTNER role safely (never ADMIN)
        accountService.ensurePartnerRole(responder);

        PartnershipMember member = memberRepository.findByPartnershipIdAndUserId(p.getId(), responder.getId())
                .orElseGet(PartnershipMember::new);
        member.setPartnership(p);
        member.setUser(responder);
        member.setMemberRole("PARTNER");
        member.setProfitSharePct(inv.getProposedProfitPct());
        member.setExpenseSharePct(inv.getProposedExpensePct());
        member.setOpeningBalance(BigDecimal.ZERO);
        member.setStatus("ACTIVE");
        member.setJoinedAt(Instant.now());
        memberRepository.save(member);

        // Activate partnership once shares sum to 100% (or at least 2 active members exist)
        List<PartnershipMember> active = memberRepository.findByPartnershipIdAndStatus(p.getId(), "ACTIVE");
        BigDecimal totalProfit = active.stream().map(PartnershipMember::getProfitSharePct)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalProfit.compareTo(HUNDRED) == 0) {
            p.setStatus(PartnershipStatus.ACTIVE);
        }
        int nextVersion = p.getCurrentVersionNo() + 1;
        p.setCurrentVersionNo(nextVersion);
        partnershipRepository.save(p);

        // Supersede previous version record, preserve full history!
        agreementVersionRepository.findByPartnershipIdOrderByVersionNoDesc(p.getId()).forEach(av -> {
            if ("ACTIVE".equals(av.getStatus())) {
                av.setStatus("SUPERSEDED");
                agreementVersionRepository.save(av);
            }
        });
        saveAgreementVersion(p, responder, nextVersion,
                "Partner " + responder.getFullName() + " accepted invitation",
                buildMemberShareJson(active, true),
                buildMemberShareJson(active, false),
                p.getSettlementNote(), "ALL_OTHER_ACTIVE_PARTNERS",
                LocalDate.now(), "ACTIVE");

        notificationService.send(inv.getInvitedBy(), p.getBusiness().getId(),
                "INVITATION", "Partner joined: " + p.getName(),
                responder.getFullName() + " accepted the Partnership Vault invitation.",
                "/partnerships/" + p.getId());

        auditService.record(p.getBusiness().getId(), responder, "INVITATION_ACCEPTED",
                "PartnershipInvitation", inv.getId(),
                "Accepted invitation and activated agreement v" + nextVersion,
                "member=" + responder.getEmail() + ", profitPct=" + inv.getProposedProfitPct());
    }

    /**
     * Creates a consequential change request requiring independent approval from all other active partners.
     */
    @Transactional
    public PartnershipChangeRequest submitChangeRequest(Partnership partnership, User requester,
                                                        String requestType, String proposedSummary,
                                                        String proposedPayloadJson, String reason) {
        List<PartnershipMember> activeMembers = memberRepository.findByPartnershipIdAndStatus(partnership.getId(), "ACTIVE");
        boolean isMember = activeMembers.stream().anyMatch(m -> m.getUser().getId().equals(requester.getId()))
                || partnership.getBusiness().getOwner().getId().equals(requester.getId());
        if (!isMember) {
            throw new AccessDeniedException("Only active partners can submit change requests.");
        }

        List<User> requiredApprovers = activeMembers.stream()
                .map(PartnershipMember::getUser)
                .filter(u -> !u.getId().equals(requester.getId()))
                .toList();
        if (requiredApprovers.isEmpty()) {
            throw new BusinessRuleException("At least one other active partner is required to approve consequential changes.");
        }

        PartnershipChangeRequest req = new PartnershipChangeRequest();
        req.setPartnership(partnership);
        req.setRequestedBy(requester);
        req.setRequestType(requestType);
        req.setTargetEntity("Partnership");
        req.setTargetRecordId(partnership.getId());
        req.setOriginalRecordVersion(partnership.getVersion());
        req.setProposedSummary(proposedSummary.trim());
        req.setProposedPayloadJson(proposedPayloadJson != null && !proposedPayloadJson.isBlank() ? proposedPayloadJson : "{}");
        req.setReason(reason.trim());
        req.setStatus(ChangeRequestStatus.PENDING);
        PartnershipChangeRequest saved = changeRequestRepository.save(req);

        for (User approver : requiredApprovers) {
            Approval app = new Approval();
            app.setChangeRequest(saved);
            app.setApproverUser(approver);
            app.setDecision(ApprovalDecision.PENDING);
            approvalRepository.save(app);

            notificationService.send(approver, partnership.getBusiness().getId(),
                    "APPROVAL", "Approval needed: " + partnership.getName(),
                    requester.getFullName() + " requested: " + proposedSummary,
                    "/approvals");
        }

        auditService.record(partnership.getBusiness().getId(), requester, "CHANGE_REQUEST_SUBMITTED",
                "PartnershipChangeRequest", saved.getId(), reason,
                "type=" + requestType + ", baseVersion=" + partnership.getVersion());
        return saved;
    }

    /**
     * Independent partner approval/rejection.
     * Requester is strictly forbidden from approving their own request.
     * Rejects stale requests if the partnership version moved since submission.
     */
    @Transactional
    public void decideChangeRequest(Long requestId, User actor, boolean approve, String comment) {
        PartnershipChangeRequest req = changeRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found."));
        if (req.getStatus() != ChangeRequestStatus.PENDING) {
            throw new BusinessRuleException("Change request is already resolved (" + req.getStatus() + ").");
        }
        // Requester can never approve their own request!
        if (req.getRequestedBy().getId().equals(actor.getId())) {
            throw new AccessDeniedException("Requesters cannot approve or reject their own change requests.");
        }

        Approval approval = approvalRepository.findByChangeRequestIdAndApproverUserId(req.getId(), actor.getId())
                .orElseThrow(() -> new AccessDeniedException("You are not a designated approver for this request."));
        if (approval.getDecision() != ApprovalDecision.PENDING) {
            throw new BusinessRuleException("You have already submitted a decision for this request.");
        }

        Partnership p = req.getPartnership();
        // Optimistic staleness guard
        if (approve && req.getOriginalRecordVersion() != null
                && !req.getOriginalRecordVersion().equals(p.getVersion())) {
            req.setStatus(ChangeRequestStatus.SUPERSEDED);
            req.setResolutionNote("Marked stale because the underlying agreement changed since request submission.");
            req.setResolvedAt(Instant.now());
            changeRequestRepository.save(req);
            throw new BusinessRuleException("This request is stale because the partnership was updated. Please submit a fresh request.");
        }

        approval.setDecision(approve ? ApprovalDecision.APPROVED : ApprovalDecision.REJECTED);
        approval.setComment(comment);
        approval.setDecidedAt(Instant.now());
        approvalRepository.save(approval);

        if (!approve) {
            req.setStatus(ChangeRequestStatus.REJECTED);
            req.setResolutionNote(comment != null && !comment.isBlank() ? comment : "Rejected by " + actor.getFullName());
            req.setResolvedAt(Instant.now());
            changeRequestRepository.save(req);

            notificationService.send(req.getRequestedBy(), p.getBusiness().getId(),
                    "APPROVAL", "Change request rejected",
                    actor.getFullName() + " rejected: " + req.getProposedSummary(),
                    "/partnerships/" + p.getId());

            auditService.record(p.getBusiness().getId(), actor, "CHANGE_REQUEST_REJECTED",
                    "PartnershipChangeRequest", req.getId(), req.getResolutionNote(), null,
                    "status=REJECTED", req.getId());
            return;
        }

        // Check if ALL required approvers have approved
        List<Approval> allApprovals = approvalRepository.findByChangeRequestIdOrderByIdAsc(req.getId());
        boolean allApproved = allApprovals.stream().allMatch(a -> a.getDecision() == ApprovalDecision.APPROVED);
        if (allApproved) {
            req.setStatus(ChangeRequestStatus.APPROVED);
            req.setResolutionNote("Approved by all required partners.");
            req.setResolvedAt(Instant.now());
            changeRequestRepository.save(req);

            // Preserve previous version and create a new immutable AgreementVersion record
            int nextVersion = p.getCurrentVersionNo() + 1;
            p.setCurrentVersionNo(nextVersion);
            if ("SETTLEMENT_TERMS".equals(req.getRequestType())) {
                p.setSettlementNote(req.getProposedSummary());
            }
            partnershipRepository.save(p);

            List<PartnershipMember> active = memberRepository.findByPartnershipIdAndStatus(p.getId(), "ACTIVE");
            agreementVersionRepository.findByPartnershipIdOrderByVersionNoDesc(p.getId()).forEach(av -> {
                if ("ACTIVE".equals(av.getStatus())) {
                    av.setStatus("SUPERSEDED");
                    agreementVersionRepository.save(av);
                }
            });
            saveAgreementVersion(p, actor, nextVersion,
                    "Approved CR #" + req.getId() + ": " + req.getProposedSummary(),
                    buildMemberShareJson(active, true),
                    buildMemberShareJson(active, false),
                    p.getSettlementNote(), "ALL_OTHER_ACTIVE_PARTNERS",
                    LocalDate.now(), "ACTIVE");

            notificationService.send(req.getRequestedBy(), p.getBusiness().getId(),
                    "APPROVAL", "Change request approved",
                    "All required partners approved: " + req.getProposedSummary() + " (v" + nextVersion + ").",
                    "/partnerships/" + p.getId());

            auditService.record(p.getBusiness().getId(), actor, "CHANGE_REQUEST_APPROVED",
                    "PartnershipChangeRequest", req.getId(), req.getReason(), null,
                    "status=APPROVED, newAgreementVersion=" + nextVersion, req.getId());
        }
    }

    private void saveAgreementVersion(Partnership p, User creator, int versionNo, String summary,
                                      String profitJson, String expenseJson, String settlementRules,
                                      String approvalPolicy, LocalDate effectiveDate, String status) {
        AgreementVersion av = new AgreementVersion();
        av.setPartnership(p);
        av.setVersionNo(versionNo);
        av.setSummary(summary);
        av.setProfitTermsJson(profitJson);
        av.setExpenseTermsJson(expenseJson);
        av.setSettlementRules(settlementRules);
        av.setApprovalPolicy(approvalPolicy);
        av.setEffectiveDate(effectiveDate);
        av.setStatus(status);
        av.setCreatedBy(creator);
        agreementVersionRepository.save(av);
    }

    private String buildMemberShareJson(List<PartnershipMember> members, boolean profit) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < members.size(); i++) {
            if (i > 0) sb.append(',');
            PartnershipMember m = members.get(i);
            BigDecimal pct = profit ? m.getProfitSharePct() : m.getExpenseSharePct();
            sb.append('"').append(m.getUser().getEmail()).append("\":").append(pct.toPlainString());
        }
        return sb.append('}').toString();
    }

    private void validatePctRange(BigDecimal pct, String label) {
        if (pct == null || pct.compareTo(BigDecimal.ZERO) < 0 || pct.compareTo(HUNDRED) > 0) {
            throw new BusinessRuleException(label + " must be between 0% and 100%.");
        }
    }

    public static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 hashing unavailable", e);
        }
    }

    public List<Partnership> listForBusiness(Long businessId) {
        return partnershipRepository.findByBusinessIdOrderByCreatedAtDesc(businessId);
    }

    public List<PartnershipMember> listMembers(Long partnershipId) {
        return memberRepository.findByPartnershipIdOrderByIdAsc(partnershipId);
    }

    public List<AgreementVersion> listVersions(Long partnershipId) {
        return agreementVersionRepository.findByPartnershipIdOrderByVersionNoDesc(partnershipId);
    }

    public List<PartnershipInvitation> listInvitations(Long partnershipId) {
        return invitationRepository.findByPartnershipIdOrderByCreatedAtDesc(partnershipId);
    }

    public List<PartnershipInvitation> listPendingInvitationsForEmail(String email) {
        return invitationRepository.findByIntendedEmailIgnoreCaseAndStatusOrderByCreatedAtDesc(email, InvitationStatus.PENDING);
    }

    public List<PartnershipChangeRequest> listChangeRequests(Long partnershipId) {
        return changeRequestRepository.findByPartnershipIdOrderByCreatedAtDesc(partnershipId);
    }

    public List<Approval> listPendingApprovalsForUser(Long userId) {
        return approvalRepository.findByApproverUserIdAndDecisionOrderByCreatedAtDesc(userId, ApprovalDecision.PENDING);
    }

    public List<PartnershipMember> listMembershipsForUser(Long userId) {
        return memberRepository.findByUserIdAndStatus(userId, "ACTIVE");
    }
}
