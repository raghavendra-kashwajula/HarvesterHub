package com.harvesterhub.controller;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipInvitation;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.entity.enums.SettlementEntryType;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.financial.FinancialEngineService;
import com.harvesterhub.repository.ApprovalRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.ExpensePaymentService;
import com.harvesterhub.service.PartnershipService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PartnershipController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final PartnershipService partnershipService;
    private final ExpensePaymentService expensePaymentService;
    private final FinancialEngineService financialEngine;
    private final ApprovalRepository approvalRepository;

    public PartnershipController(AuthorizationService authService,
                                 AccountService accountService,
                                 PartnershipService partnershipService,
                                 ExpensePaymentService expensePaymentService,
                                 FinancialEngineService financialEngine,
                                 ApprovalRepository approvalRepository) {
        this.authService = authService;
        this.accountService = accountService;
        this.partnershipService = partnershipService;
        this.expensePaymentService = expensePaymentService;
        this.financialEngine = financialEngine;
        this.approvalRepository = approvalRepository;
    }

    @GetMapping("/partnerships")
    public String list(Model model) {
        User user = authService.getCurrentUser();
        List<Partnership> partnerships;
        if (user.hasRole(RoleName.OWNER) || user.hasRole(RoleName.ADMIN)) {
            Business biz = accountService.getOrCreatePrimaryBusiness(user);
            partnerships = partnershipService.listForBusiness(biz.getId());
        } else {
            partnerships = partnershipService.listMembershipsForUser(user.getId())
                    .stream().map(m -> m.getPartnership()).toList();
        }
        model.addAttribute("partnerships", partnerships);
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("isOwner", user.hasRole(RoleName.OWNER) || user.hasRole(RoleName.ADMIN));
        return "partnerships/list";
    }

    @PostMapping("/partnerships/new")
    public String create(@RequestParam String name,
                         @RequestParam BigDecimal leadProfitPct,
                         @RequestParam BigDecimal leadExpensePct,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate effectiveDate,
                         @RequestParam(required = false) String settlementNote,
                         RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        if (!user.hasRole(RoleName.OWNER) && !user.hasRole(RoleName.ADMIN)) {
            throw new AccessDeniedException("Only business owners can create partnerships.");
        }
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            Partnership p = partnershipService.createPartnership(biz, user, name, leadProfitPct,
                    leadExpensePct, effectiveDate, settlementNote);
            ra.addFlashAttribute("successMsg", "Partnership created. Invite your partner via Partnership Vault.");
            return "redirect:/partnerships/" + p.getId();
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/partnerships";
        }
    }

    @GetMapping("/partnerships/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User user = authService.getCurrentUser();
        Partnership p = authService.requirePartnershipAccess(id, user);
        var changeRequests = partnershipService.listChangeRequests(id);
        Map<Long, List<com.harvesterhub.entity.Approval>> approvalsMap = new LinkedHashMap<>();
        changeRequests.forEach(cr -> approvalsMap.put(cr.getId(), approvalRepository.findByChangeRequestIdOrderByIdAsc(cr.getId())));

        model.addAttribute("partnership", p);
        model.addAttribute("members", partnershipService.listMembers(id));
        model.addAttribute("versions", partnershipService.listVersions(id));
        model.addAttribute("invitations", partnershipService.listInvitations(id));
        model.addAttribute("changeRequests", changeRequests);
        model.addAttribute("approvalsMap", approvalsMap);
        model.addAttribute("statements", financialEngine.computePartnershipStatements(id));
        model.addAttribute("isBusinessOwner", p.getBusiness().getOwner().getId().equals(user.getId()) || authService.isAdmin(user));
        model.addAttribute("today", LocalDate.now());
        return "partnerships/detail";
    }

    @PostMapping("/partnerships/{id}/invite")
    public String invite(@PathVariable Long id,
                         @RequestParam String intendedEmail,
                         @RequestParam BigDecimal proposedProfitPct,
                         @RequestParam BigDecimal proposedExpensePct,
                         @RequestParam(required = false) String proposedTerms,
                         RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Partnership p = authService.requirePartnershipAccess(id, user);
        authService.requireBusinessOwnerOnly(p.getBusiness(), user);
        try {
            var created = partnershipService.createInvitation(p, user, intendedEmail,
                    proposedProfitPct, proposedExpensePct, proposedTerms);
            ra.addFlashAttribute("successMsg", "Invitation created for " + intendedEmail + ".");
            // Shown once so owner can share securely in local/offline environments
            ra.addFlashAttribute("generatedInviteToken", created.rawToken());
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/partnerships/" + id;
    }

    @PostMapping("/partnerships/{id}/change-request")
    public String submitChangeRequest(@PathVariable Long id,
                                      @RequestParam String requestType,
                                      @RequestParam String proposedSummary,
                                      @RequestParam String reason,
                                      RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Partnership p = authService.requirePartnershipAccess(id, user);
        try {
            partnershipService.submitChangeRequest(p, user, requestType, proposedSummary,
                    "{\"summary\":\"" + proposedSummary.replace("\"", "'") + "\"}", reason);
            ra.addFlashAttribute("successMsg", "Change request submitted for independent partner approval.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/partnerships/" + id;
    }

    @PostMapping("/partnerships/{id}/movement")
    public String recordMovement(@PathVariable Long id,
                                 @RequestParam Long partnerUserId,
                                 @RequestParam SettlementEntryType movementType,
                                 @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate entryDate,
                                 @RequestParam BigDecimal amount,
                                 @RequestParam(defaultValue = "BANK_TRANSFER") String paymentMethod,
                                 @RequestParam(required = false) String referenceNo,
                                 @RequestParam(required = false) String description,
                                 RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Partnership p = authService.requirePartnershipAccess(id, user);
        authService.requireBusinessOwnerOnly(p.getBusiness(), user);
        try {
            expensePaymentService.recordPartnerCashMovement(p.getBusiness(), user, id, partnerUserId,
                    movementType, entryDate, amount, paymentMethod, referenceNo, description);
            ra.addFlashAttribute("successMsg", "Partner cash movement recorded (kept separate from operating profit).");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/partnerships/" + id;
    }

    @GetMapping("/vault")
    public String vault(@RequestParam(required = false) String token, Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("pendingInvitations", partnershipService.listPendingInvitationsForEmail(user.getEmail()));
        model.addAttribute("myMemberships", partnershipService.listMembershipsForUser(user.getId()));
        if (token != null && !token.isBlank()) {
            try {
                PartnershipInvitation inv = partnershipService.findValidInvitationByToken(token);
                model.addAttribute("previewInvitation", inv);
                model.addAttribute("previewToken", token.trim());
                model.addAttribute("tokenMatchesUser", inv.getIntendedEmail().equalsIgnoreCase(user.getEmail()));
            } catch (Exception ex) {
                model.addAttribute("errorMsg", ex.getMessage());
            }
        }
        return "partnerships/vault";
    }

    @PostMapping("/vault/respond")
    public String vaultRespond(@RequestParam String token,
                               @RequestParam boolean accept,
                               RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        try {
            partnershipService.respondToInvitation(token, user, accept);
            ra.addFlashAttribute("successMsg", accept
                    ? "Invitation accepted. Agreement version updated."
                    : "Invitation declined.");
        } catch (BusinessRuleException | AccessDeniedException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/vault";
    }

    @GetMapping("/approvals")
    public String approvals(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("pendingApprovals", partnershipService.listPendingApprovalsForUser(user.getId()));
        return "partnerships/approvals";
    }

    @PostMapping("/approvals/{requestId}/decide")
    public String decide(@PathVariable Long requestId,
                         @RequestParam boolean approve,
                         @RequestParam(required = false) String comment,
                         RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        try {
            partnershipService.decideChangeRequest(requestId, user, approve, comment);
            ra.addFlashAttribute("successMsg", approve ? "Approval recorded." : "Request rejected.");
        } catch (BusinessRuleException | AccessDeniedException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/approvals";
    }

    @GetMapping("/settlements")
    public String settlements(Model model) {
        User user = authService.getCurrentUser();
        Map<Partnership, List<FinancialEngineService.PartnerStatement>> statementsByPartnership = new LinkedHashMap<>();
        if (user.hasRole(RoleName.OWNER) || user.hasRole(RoleName.ADMIN)) {
            Business biz = accountService.getOrCreatePrimaryBusiness(user);
            for (Partnership p : partnershipService.listForBusiness(biz.getId())) {
                statementsByPartnership.put(p, financialEngine.computePartnershipStatements(p.getId()));
            }
        } else {
            for (var m : partnershipService.listMembershipsForUser(user.getId())) {
                Partnership p = m.getPartnership();
                statementsByPartnership.put(p, financialEngine.computePartnershipStatements(p.getId()));
            }
        }
        model.addAttribute("statementsByPartnership", statementsByPartnership);
        return "partnerships/settlements";
    }
}
