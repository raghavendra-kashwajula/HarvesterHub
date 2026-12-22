package com.harvesterhub.controller;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.PeriodClosing;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.FinancialEngineService;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.ClosingService;
import com.harvesterhub.service.EmployeeWageService;
import com.harvesterhub.service.FarmerService;
import com.harvesterhub.service.FuelService;
import com.harvesterhub.service.NotificationService;
import com.harvesterhub.service.PartnershipService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.LocalDate;
import java.time.YearMonth;

@Controller
public class ClosingReportController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final ClosingService closingService;
    private final PeriodClosingRepository closingRepository;
    private final FinancialEngineService financialEngine;
    private final PartnershipService partnershipService;
    private final FuelService fuelService;
    private final FarmerService farmerService;
    private final EmployeeWageService employeeWageService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public ClosingReportController(AuthorizationService authService,
                                 AccountService accountService,
                                 ClosingService closingService,
                                 PeriodClosingRepository closingRepository,
                                 FinancialEngineService financialEngine,
                                 PartnershipService partnershipService,
                                 FuelService fuelService,
                                 FarmerService farmerService,
                                 EmployeeWageService employeeWageService,
                                 AuditService auditService,
                                 NotificationService notificationService) {
        this.authService = authService;
        this.accountService = accountService;
        this.closingService = closingService;
        this.closingRepository = closingRepository;
        this.financialEngine = financialEngine;
        this.partnershipService = partnershipService;
        this.fuelService = fuelService;
        this.farmerService = farmerService;
        this.employeeWageService = employeeWageService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @GetMapping("/closing")
    public String closing(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        YearMonth prev = YearMonth.now().minusMonths(1);
        model.addAttribute("closings", closingService.listClosings(biz.getId()));
        model.addAttribute("partnerships", partnershipService.listForBusiness(biz.getId()));
        model.addAttribute("defaultLabel", prev.getMonth().name().charAt(0)
                + prev.getMonth().name().substring(1).toLowerCase() + " " + prev.getYear());
        model.addAttribute("defaultStart", prev.atDay(1));
        model.addAttribute("defaultEnd", prev.atEndOfMonth());
        return "reports/closing";
    }

    @PostMapping("/closing")
    public String closePeriod(@RequestParam String periodLabel,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                              @RequestParam(required = false) Long partnershipId,
                              @RequestParam(defaultValue = "false") boolean postProfitAllocations,
                              @RequestParam(required = false) String notes,
                              RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            PeriodClosing pc = closingService.closePeriod(biz, user, periodLabel, startDate, endDate,
                    partnershipId, postProfitAllocations, notes);
            ra.addFlashAttribute("successMsg", "Period closed and snapshot saved: " + pc.getPeriodLabel());
            return "redirect:/closing/" + pc.getId();
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/closing";
        }
    }

    @GetMapping("/closing/{id}")
    public String closingDetail(@PathVariable Long id, Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        PeriodClosing pc = closingRepository.findByIdAndBusinessId(id, biz.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Closing snapshot not found."));
        model.addAttribute("closing", pc);
        model.addAttribute("lines", closingService.listLines(pc.getId()));
        return "reports/closing-detail";
    }

    @GetMapping("/reports")
    public String reports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
                          @RequestParam(required = false) String preset,
                          Model model) {
        User user = authService.getCurrentUser();
        Business biz;
        if (user.hasRole(RoleName.OWNER) || user.hasRole(RoleName.ADMIN)) {
            biz = accountService.getOrCreatePrimaryBusiness(user);
        } else {
            var memberships = partnershipService.listMembershipsForUser(user.getId());
            if (memberships.isEmpty()) {
                model.addAttribute("noBusiness", true);
                return "reports/index";
            }
            biz = memberships.get(0).getPartnership().getBusiness();
        }

        LocalDate today = LocalDate.now();
        LocalDate resolvedStart = start;
        LocalDate resolvedEnd = end;
        if (resolvedStart == null || resolvedEnd == null) {
            if ("today".equals(preset)) {
                resolvedStart = today;
                resolvedEnd = today;
            } else if ("prevMonth".equals(preset)) {
                YearMonth pm = YearMonth.now().minusMonths(1);
                resolvedStart = pm.atDay(1);
                resolvedEnd = pm.atEndOfMonth();
            } else if ("fy".equals(preset)) {
                resolvedStart = financialEngine.financialYearStart(today, biz.getFinancialYearStartMonth());
                resolvedEnd = today;
            } else {
                YearMonth cm = YearMonth.now();
                resolvedStart = cm.atDay(1);
                resolvedEnd = cm.atEndOfMonth();
            }
        }

        model.addAttribute("business", biz);
        model.addAttribute("start", resolvedStart);
        model.addAttribute("end", resolvedEnd);
        model.addAttribute("summary", financialEngine.computePeriodSummary(biz.getId(), resolvedStart, resolvedEnd));
        model.addAttribute("machineRows", financialEngine.computeProfitByMachine(biz.getId()));
        model.addAttribute("fuelStock", fuelService.currentStock(biz.getId()));
        model.addAttribute("outstandingReceivables", farmerService.totalOutstandingReceivables(biz.getId()));
        model.addAttribute("outstandingWages", employeeWageService.totalOutstandingWages(biz.getId()));
        return "reports/index";
    }

    @GetMapping("/audit")
    public String audit(Model model) {
        User user = authService.getCurrentUser();
        if (user.hasRole(RoleName.OWNER) || user.hasRole(RoleName.ADMIN)) {
            Business biz = accountService.getOrCreatePrimaryBusiness(user);
            model.addAttribute("events", auditService.listForBusiness(biz.getId()));
        } else {
            var memberships = partnershipService.listMembershipsForUser(user.getId());
            if (!memberships.isEmpty()) {
                Long bizId = memberships.get(0).getPartnership().getBusiness().getId();
                model.addAttribute("events", auditService.listForBusiness(bizId));
            } else {
                model.addAttribute("events", java.util.List.of());
            }
        }
        return "reports/audit";
    }

    @GetMapping("/notifications")
    public String notifications(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("notifications", notificationService.listForUser(user.getId()));
        return "reports/notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id) {
        User user = authService.getCurrentUser();
        notificationService.markRead(id, user.getId());
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllRead() {
        User user = authService.getCurrentUser();
        notificationService.markAllRead(user.getId());
        return "redirect:/notifications";
    }

    @GetMapping("/profile")
    public String profile(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("user", user);
        model.addAttribute("profile", accountService.getOrCreateProfile(user));
        return "auth/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@RequestParam String fullName,
                                @RequestParam(required = false) String phone,
                                @RequestParam(required = false) String address,
                                @RequestParam(required = false) String village,
                                @RequestParam(required = false) String district,
                                @RequestParam(required = false) String state,
                                @RequestParam(required = false) String licenseNumber,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate licenseExpiry,
                                @RequestParam(required = false) String emergencyContact,
                                @RequestParam(required = false) String bio,
                                RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        accountService.updateProfile(user, fullName, phone, address, village, district, state,
                licenseNumber, licenseExpiry, emergencyContact, bio);
        ra.addFlashAttribute("successMsg", "Profile saved.");
        return "redirect:/profile";
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("business", accountService.getOrCreatePrimaryBusiness(user));
        return "owner/settings";
    }

    @PostMapping("/settings")
    public String updateSettings(@RequestParam String name,
                                 @RequestParam(required = false) String registrationNo,
                                 @RequestParam(required = false) String village,
                                 @RequestParam(required = false) String district,
                                 @RequestParam(required = false) String state,
                                 @RequestParam(required = false) String contactPhone,
                                 @RequestParam(defaultValue = "4") int financialYearStartMonth,
                                 RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        accountService.updateBusinessSettings(biz, user, name, registrationNo, village, district,
                state, contactPhone, financialYearStartMonth);
        ra.addFlashAttribute("successMsg", "Business settings updated.");
        return "redirect:/settings";
    }
}
