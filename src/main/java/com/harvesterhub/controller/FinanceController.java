package com.harvesterhub.controller;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.AllocationMode;
import com.harvesterhub.entity.enums.EmployeeRoleType;
import com.harvesterhub.entity.enums.PayerType;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.financial.FinancialEngineService;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.EmployeeWageService;
import com.harvesterhub.service.ExpensePaymentService;
import com.harvesterhub.service.FuelService;
import com.harvesterhub.service.PartnershipService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class FinanceController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final ExpensePaymentService expensePaymentService;
    private final FuelService fuelService;
    private final EmployeeWageService employeeWageService;
    private final FinancialEngineService financialEngine;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final PartnershipService partnershipService;
    private final UserRepository userRepository;

    public FinanceController(AuthorizationService authService,
                             AccountService accountService,
                             ExpensePaymentService expensePaymentService,
                             FuelService fuelService,
                             EmployeeWageService employeeWageService,
                             FinancialEngineService financialEngine,
                             MachineRepository machineRepository,
                             WorkEntryRepository workEntryRepository,
                             PartnershipService partnershipService,
                             UserRepository userRepository) {
        this.authService = authService;
        this.accountService = accountService;
        this.expensePaymentService = expensePaymentService;
        this.fuelService = fuelService;
        this.employeeWageService = employeeWageService;
        this.financialEngine = financialEngine;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.partnershipService = partnershipService;
        this.userRepository = userRepository;
    }

    @GetMapping("/finance")
    public String financeHome(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("summary", financialEngine.computeAllTimeSummary(biz.getId()));
        model.addAttribute("expenses", expensePaymentService.listExpenses(biz.getId()));
        model.addAttribute("payments", expensePaymentService.listPayments(biz.getId()));
        model.addAttribute("categories", expensePaymentService.listCategories());
        model.addAttribute("machines", machineRepository.findByBusinessIdOrderByMachineNameAsc(biz.getId()));
        model.addAttribute("works", workEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(biz.getId()));
        model.addAttribute("partnerships", partnershipService.listForBusiness(biz.getId()));
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("payerTypes", PayerType.values());
        model.addAttribute("allocationModes", AllocationMode.values());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("today", LocalDate.now());
        return "finance/overview";
    }

    @PostMapping("/finance/expenses")
    public String createExpense(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expenseDate,
                                @RequestParam Long categoryId,
                                @RequestParam BigDecimal amount,
                                @RequestParam String description,
                                @RequestParam(required = false) Long machineId,
                                @RequestParam(required = false) Long workEntryId,
                                @RequestParam(required = false) Long partnershipId,
                                @RequestParam(defaultValue = "BUSINESS") PayerType payerType,
                                @RequestParam(required = false) Long actualPayerUserId,
                                @RequestParam(defaultValue = "BUSINESS_ONLY") AllocationMode allocationMode,
                                @RequestParam(defaultValue = "PAID") PaymentStatus paymentStatus,
                                @RequestParam(required = false) String receiptRef,
                                @RequestParam(required = false) String notes,
                                RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            expensePaymentService.recordExpense(biz, user, expenseDate, categoryId, amount, description,
                    machineId, workEntryId, partnershipId, payerType, actualPayerUserId,
                    allocationMode, paymentStatus, receiptRef, notes);
            ra.addFlashAttribute("successMsg", "Expense recorded in Operations Ledger.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/finance";
    }

    @PostMapping("/finance/expenses/{id}/pay")
    public String payExpense(@PathVariable Long id,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                             @RequestParam BigDecimal amount,
                             @RequestParam(defaultValue = "CASH") String paymentMethod,
                             @RequestParam(required = false) String referenceNo,
                             @RequestParam(required = false) String notes,
                             RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            expensePaymentService.recordExpensePayment(biz, user, id, paymentDate, amount, paymentMethod, referenceNo, notes);
            ra.addFlashAttribute("successMsg", "Expense payment recorded in Cash Ledger.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/finance";
    }

    @GetMapping("/fuel")
    public String fuel(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("stock", fuelService.currentStock(biz.getId()));
        model.addAttribute("purchases", fuelService.listPurchases(biz.getId()));
        model.addAttribute("consumptions", fuelService.listConsumptions(biz.getId()));
        model.addAttribute("movements", fuelService.listMovements(biz.getId()));
        model.addAttribute("machines", machineRepository.findByBusinessIdOrderByMachineNameAsc(biz.getId()));
        model.addAttribute("works", workEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(biz.getId()));
        model.addAttribute("users", userRepository.findAll());
        model.addAttribute("payerTypes", PayerType.values());
        model.addAttribute("paymentStatuses", PaymentStatus.values());
        model.addAttribute("today", LocalDate.now());
        return "finance/fuel";
    }

    @PostMapping("/fuel/purchase")
    public String purchaseFuel(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseDate,
                               @RequestParam(required = false) Long machineId,
                               @RequestParam BigDecimal quantityLitres,
                               @RequestParam BigDecimal totalCost,
                               @RequestParam(required = false) String supplier,
                               @RequestParam(required = false) String invoiceRef,
                               @RequestParam(defaultValue = "BUSINESS") PayerType payerType,
                               @RequestParam(required = false) Long actualPayerUserId,
                               @RequestParam(defaultValue = "PAID") PaymentStatus paymentStatus,
                               @RequestParam(required = false) String notes,
                               RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            fuelService.recordPurchase(biz, user, purchaseDate, machineId, quantityLitres, totalCost,
                    supplier, invoiceRef, payerType, actualPayerUserId, paymentStatus, notes);
            ra.addFlashAttribute("successMsg", "Diesel purchase added to inventory using weighted-average cost.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/fuel";
    }

    @PostMapping("/fuel/consume")
    public String consumeFuel(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate consumptionDate,
                              @RequestParam Long machineId,
                              @RequestParam(required = false) Long workEntryId,
                              @RequestParam BigDecimal quantityLitres,
                              @RequestParam(required = false) BigDecimal operatingHours,
                              @RequestParam(required = false) String notes,
                              RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            fuelService.recordConsumption(biz, user, consumptionDate, machineId, workEntryId, quantityLitres, operatingHours, notes);
            ra.addFlashAttribute("successMsg", "Diesel consumption deducted from stock and recognized once as an operating expense.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/fuel";
    }

    @GetMapping("/employees")
    public String employees(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("employees", employeeWageService.listEmployees(biz.getId()));
        model.addAttribute("roleTypes", EmployeeRoleType.values());
        model.addAttribute("today", LocalDate.now());
        return "operations/employees";
    }

    @PostMapping("/employees/new")
    public String createEmployee(@RequestParam String fullName,
                                 @RequestParam EmployeeRoleType roleType,
                                 @RequestParam(required = false) String phone,
                                 @RequestParam(required = false) String address,
                                 @RequestParam(required = false) String licenseNumber,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate licenseExpiry,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joiningDate,
                                 @RequestParam(defaultValue = "0") BigDecimal defaultDailyWage,
                                 @RequestParam(required = false) String linkEmail,
                                 @RequestParam(required = false) String notes,
                                 RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        employeeWageService.createEmployee(biz, user, fullName, roleType, phone, address,
                licenseNumber, licenseExpiry, joiningDate, defaultDailyWage, linkEmail, notes);
        ra.addFlashAttribute("successMsg", "Employee added.");
        return "redirect:/employees";
    }

    @GetMapping("/wages")
    public String wages(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("wages", employeeWageService.listWageEntries(biz.getId()));
        model.addAttribute("payments", employeeWageService.listWagePayments(biz.getId()));
        model.addAttribute("employees", employeeWageService.listEmployees(biz.getId()));
        model.addAttribute("machines", machineRepository.findByBusinessIdOrderByMachineNameAsc(biz.getId()));
        model.addAttribute("works", workEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(biz.getId()));
        model.addAttribute("totalOutstanding", employeeWageService.totalOutstandingWages(biz.getId()));
        model.addAttribute("today", LocalDate.now());
        return "finance/wages";
    }

    @PostMapping("/wages/new")
    public String createWage(@RequestParam Long employeeId,
                             @RequestParam(required = false) Long machineId,
                             @RequestParam(required = false) Long workEntryId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate,
                             @RequestParam BigDecimal wageEarned,
                             @RequestParam(defaultValue = "0") BigDecimal adjustments,
                             @RequestParam(required = false) String notes,
                             RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            employeeWageService.recordWageEntry(biz, user, employeeId, machineId, workEntryId,
                    workDate, wageEarned, adjustments, notes);
            ra.addFlashAttribute("successMsg", "Wage accrued as unpaid obligation. Record payment separately when paid.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/wages";
    }

    @PostMapping("/wages/{id}/pay")
    public String payWage(@PathVariable Long id,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                          @RequestParam BigDecimal amount,
                          @RequestParam(defaultValue = "CASH") String paymentMethod,
                          @RequestParam(required = false) String referenceNo,
                          @RequestParam(required = false) String notes,
                          RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            employeeWageService.recordWagePayment(biz, user, id, paymentDate, amount, paymentMethod, referenceNo, notes);
            ra.addFlashAttribute("successMsg", "Wage payment recorded.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/wages";
    }
}
