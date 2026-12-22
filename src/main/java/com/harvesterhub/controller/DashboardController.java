package com.harvesterhub.controller;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.MachineStatus;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.financial.FinancialEngineService;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.BusinessRepository;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.EmployeeWageService;
import com.harvesterhub.service.FarmerService;
import com.harvesterhub.service.FuelService;
import com.harvesterhub.service.PartnershipService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Controller
public class DashboardController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final FinancialEngineService financialEngine;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final ExpenseRepository expenseRepository;
    private final PaymentRepository paymentRepository;
    private final FarmerService farmerService;
    private final FuelService fuelService;
    private final EmployeeWageService employeeWageService;
    private final PartnershipService partnershipService;
    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final AuditService auditService;

    public DashboardController(AuthorizationService authService,
                               AccountService accountService,
                               FinancialEngineService financialEngine,
                               MachineRepository machineRepository,
                               WorkEntryRepository workEntryRepository,
                               ExpenseRepository expenseRepository,
                               PaymentRepository paymentRepository,
                               FarmerService farmerService,
                               FuelService fuelService,
                               EmployeeWageService employeeWageService,
                               PartnershipService partnershipService,
                               UserRepository userRepository,
                               BusinessRepository businessRepository,
                               AuditService auditService) {
        this.authService = authService;
        this.accountService = accountService;
        this.financialEngine = financialEngine;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.farmerService = farmerService;
        this.fuelService = fuelService;
        this.employeeWageService = employeeWageService;
        this.partnershipService = partnershipService;
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.auditService = auditService;
    }

    @GetMapping("/owner/dashboard")
    public String ownerDashboard(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        Long bizId = biz.getId();

        LocalDate today = LocalDate.now();
        YearMonth thisMonth = YearMonth.now();

        FinancialEngineService.PeriodSummary todaySummary =
                financialEngine.computePeriodSummary(bizId, today, today);
        FinancialEngineService.PeriodSummary monthSummary =
                financialEngine.computePeriodSummary(bizId, thisMonth.atDay(1), thisMonth.atEndOfMonth());
        FinancialEngineService.PeriodSummary allTimeSummary =
                financialEngine.computeAllTimeSummary(bizId);

        long totalMachines = machineRepository.findByBusinessIdOrderByMachineNameAsc(bizId).size();
        long activeMachines = machineRepository.countByBusinessIdAndActiveTrue(bizId);
        long availableMachines = machineRepository.countByBusinessIdAndActiveTrueAndCurrentStatus(bizId, MachineStatus.AVAILABLE);
        long workingMachines = machineRepository.countByBusinessIdAndActiveTrueAndCurrentStatus(bizId, MachineStatus.WORKING);

        List<FinancialEngineService.MonthlyTrendPoint> trend = financialEngine.computeMonthlyTrend(bizId, 6);
        BigDecimal maxTrendVal = trend.stream()
                .flatMap(t -> java.util.stream.Stream.of(t.income(), t.expenses()))
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ONE);
        if (maxTrendVal.compareTo(BigDecimal.ZERO) <= 0) maxTrendVal = BigDecimal.ONE;

        // Compute partner net balances across business partnerships
        List<FinancialEngineService.PartnerStatement> partnerBalances = new ArrayList<>();
        partnershipService.listForBusiness(bizId).forEach(p ->
                partnerBalances.addAll(financialEngine.computePartnershipStatements(p.getId())));

        model.addAttribute("business", biz);
        model.addAttribute("periodLabel", thisMonth.getMonth().name().charAt(0)
                + thisMonth.getMonth().name().substring(1).toLowerCase() + " " + thisMonth.getYear());
        model.addAttribute("totalMachines", totalMachines);
        model.addAttribute("activeMachines", activeMachines);
        model.addAttribute("availableMachines", availableMachines);
        model.addAttribute("workingMachines", workingMachines);
        model.addAttribute("todaySummary", todaySummary);
        model.addAttribute("monthSummary", monthSummary);
        model.addAttribute("allTimeSummary", allTimeSummary);
        model.addAttribute("outstandingReceivables", farmerService.totalOutstandingReceivables(bizId));
        model.addAttribute("outstandingWages", employeeWageService.totalOutstandingWages(bizId));
        model.addAttribute("fuelStock", fuelService.currentStock(bizId));
        model.addAttribute("pendingApprovals", partnershipService.listPendingApprovalsForUser(user.getId()).size());
        model.addAttribute("pendingInvitations", partnershipService.listPendingInvitationsForEmail(user.getEmail()).size());
        model.addAttribute("recentWorks", workEntryRepository.findTop10ByBusinessIdOrderByWorkDateDescIdDesc(bizId));
        model.addAttribute("recentPayments", paymentRepository.findTop10ByBusinessIdOrderByPaymentDateDescIdDesc(bizId));
        model.addAttribute("recentExpenses", expenseRepository.findTop10ByBusinessIdOrderByExpenseDateDescIdDesc(bizId));
        model.addAttribute("machineProfitRows", financialEngine.computeProfitByMachine(bizId));
        model.addAttribute("partnerBalances", partnerBalances);
        model.addAttribute("trend", trend);
        model.addAttribute("maxTrendVal", maxTrendVal);
        return "owner/dashboard";
    }

    @GetMapping("/partner/dashboard")
    public String partnerDashboard(Model model) {
        User user = authService.getCurrentUser();
        List<PartnershipMember> memberships = partnershipService.listMembershipsForUser(user.getId());
        List<FinancialEngineService.PartnerStatement> myStatements = new ArrayList<>();
        BigDecimal netBalance = MoneyUtils.ZERO;
        for (PartnershipMember m : memberships) {
            for (FinancialEngineService.PartnerStatement st : financialEngine.computePartnershipStatements(m.getPartnership().getId())) {
                if (st.member().getUser().getId().equals(user.getId())) {
                    myStatements.add(st);
                    netBalance = MoneyUtils.safeAdd(netBalance, st.closingBalance());
                }
            }
        }
        model.addAttribute("memberships", memberships);
        model.addAttribute("myStatements", myStatements);
        model.addAttribute("netBalance", netBalance);
        model.addAttribute("pendingApprovals", partnershipService.listPendingApprovalsForUser(user.getId()));
        model.addAttribute("pendingInvitations", partnershipService.listPendingInvitationsForEmail(user.getEmail()));
        return "partner/dashboard";
    }

    @GetMapping("/driver/dashboard")
    public String driverDashboard(Model model) {
        User user = authService.getCurrentUser();
        List<Machine> assigned = machineRepository.findByAssignedDriverIdAndActiveTrue(user.getId());
        var myWages = employeeWageService.listWagesForUser(user.getId());
        BigDecimal totalEarned = myWages.stream().map(w -> w.getTotalPayable()).reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        BigDecimal totalPaid = myWages.stream().map(w -> w.getAmountPaid()).reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        BigDecimal outstanding = myWages.stream().map(w -> w.getOutstandingBalance()).reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);

        model.addAttribute("assignedMachines", assigned);
        model.addAttribute("wageCount", myWages.size());
        model.addAttribute("totalEarned", totalEarned);
        model.addAttribute("totalPaid", totalPaid);
        model.addAttribute("outstandingWages", outstanding);
        model.addAttribute("recentWages", myWages.stream().limit(8).toList());
        return "driver/dashboard";
    }

    @GetMapping("/driver/assignments")
    public String driverAssignments(Model model) {
        User user = authService.getCurrentUser();
        model.addAttribute("assignedMachines", machineRepository.findByAssignedDriverIdAndActiveTrue(user.getId()));
        return "driver/assignments";
    }

    @GetMapping("/driver/wages")
    public String driverWages(Model model) {
        User user = authService.getCurrentUser();
        var myWages = employeeWageService.listWagesForUser(user.getId());
        BigDecimal totalEarned = myWages.stream().map(w -> w.getTotalPayable()).reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        BigDecimal totalPaid = myWages.stream().map(w -> w.getAmountPaid()).reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        model.addAttribute("wages", myWages);
        model.addAttribute("totalEarned", totalEarned);
        model.addAttribute("totalPaid", totalPaid);
        model.addAttribute("outstandingWages", MoneyUtils.safeSubtract(totalEarned, totalPaid).max(MoneyUtils.ZERO));
        return "driver/wages";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("ownerCount", userRepository.countByRoleName(RoleName.OWNER));
        model.addAttribute("partnerCount", userRepository.countByRoleName(RoleName.PARTNER));
        model.addAttribute("driverCount", userRepository.countByRoleName(RoleName.DRIVER));
        model.addAttribute("totalBusinesses", businessRepository.count());
        model.addAttribute("totalMachines", machineRepository.count());
        model.addAttribute("recentAudit", auditService.listAllRecent().stream().limit(12).toList());
        return "admin/dashboard";
    }

    @GetMapping("/admin/users")
    public String adminUsers(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "admin/users";
    }

    @GetMapping("/admin/businesses")
    public String adminBusinesses(Model model) {
        model.addAttribute("businesses", businessRepository.findAll());
        return "admin/businesses";
    }

    @GetMapping("/admin/audit")
    public String adminAudit(Model model) {
        model.addAttribute("events", auditService.listAllRecent());
        return "admin/audit";
    }
}
