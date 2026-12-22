package com.harvesterhub.controller;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.WorkStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.EmployeeWageService;
import com.harvesterhub.service.FarmerService;
import com.harvesterhub.service.WorkEntryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
public class WorkFarmerController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final WorkEntryService workEntryService;
    private final FarmerService farmerService;
    private final MachineRepository machineRepository;
    private final EmployeeWageService employeeWageService;

    public WorkFarmerController(AuthorizationService authService,
                                AccountService accountService,
                                WorkEntryService workEntryService,
                                FarmerService farmerService,
                                MachineRepository machineRepository,
                                EmployeeWageService employeeWageService) {
        this.authService = authService;
        this.accountService = accountService;
        this.workEntryService = workEntryService;
        this.farmerService = farmerService;
        this.machineRepository = machineRepository;
        this.employeeWageService = employeeWageService;
    }

    @GetMapping("/work")
    public String listWork(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("works", workEntryService.listForBusiness(biz.getId()));
        model.addAttribute("machines", machineRepository.findByBusinessIdOrderByMachineNameAsc(biz.getId()));
        model.addAttribute("farmers", farmerService.listFarmers(biz.getId()));
        model.addAttribute("employees", employeeWageService.listEmployees(biz.getId()));
        model.addAttribute("workStatuses", WorkStatus.values());
        model.addAttribute("today", LocalDate.now());
        return "operations/work";
    }

    @PostMapping("/work/new")
    public String createWork(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate workDate,
                             @RequestParam Long machineId,
                             @RequestParam Long farmerId,
                             @RequestParam(required = false) String village,
                             @RequestParam String cropOrWorkType,
                             @RequestParam BigDecimal landArea,
                             @RequestParam(defaultValue = "ACRE") String areaUnit,
                             @RequestParam BigDecimal agreedRate,
                             @RequestParam(required = false) Long driverEmployeeId,
                             @RequestParam(required = false) Long helperEmployeeId,
                             @RequestParam(required = false) BigDecimal operatingHours,
                             @RequestParam(defaultValue = "COMPLETED") WorkStatus workStatus,
                             @RequestParam(required = false) String notes,
                             RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            workEntryService.createWorkEntry(biz, user, workDate, machineId, farmerId, village,
                    cropOrWorkType, landArea, areaUnit, agreedRate, driverEmployeeId, helperEmployeeId,
                    operatingHours, workStatus, notes);
            ra.addFlashAttribute("successMsg", "Work entry saved and linked receivable charge generated.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/work";
    }

    @PostMapping("/work/{id}/edit")
    public String editWork(@PathVariable Long id,
                           @RequestParam String cropOrWorkType,
                           @RequestParam BigDecimal landArea,
                           @RequestParam BigDecimal agreedRate,
                           @RequestParam WorkStatus workStatus,
                           @RequestParam(required = false) String notes,
                           @RequestParam(required = false) String editReason,
                           RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            workEntryService.updateWorkEntry(id, biz, user, cropOrWorkType, landArea, agreedRate,
                    workStatus, notes, editReason);
            ra.addFlashAttribute("successMsg", "Work entry updated without duplicating income charges.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/work";
    }

    @GetMapping("/farmers")
    public String farmers(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("farmers", farmerService.listFarmers(biz.getId()));
        model.addAttribute("charges", farmerService.listCharges(biz.getId()));
        model.addAttribute("payments", farmerService.listPayments(biz.getId()));
        model.addAttribute("totalOutstanding", farmerService.totalOutstandingReceivables(biz.getId()));
        model.addAttribute("today", LocalDate.now());
        return "operations/farmers";
    }

    @PostMapping("/farmers/new")
    public String createFarmer(@RequestParam String name,
                               @RequestParam(required = false) String phone,
                               @RequestParam(required = false) String village,
                               @RequestParam(required = false) String district,
                               @RequestParam(required = false) String notes,
                               RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        farmerService.createFarmer(biz, user, name, phone, village, district, notes);
        ra.addFlashAttribute("successMsg", "Farmer added.");
        return "redirect:/farmers";
    }

    @PostMapping("/farmers/charges/new")
    public String createCharge(@RequestParam Long farmerId,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate chargeDate,
                               @RequestParam String description,
                               @RequestParam BigDecimal amount,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dueDate,
                               RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            farmerService.createManualCharge(biz, user, farmerId, chargeDate, description, amount, dueDate);
            ra.addFlashAttribute("successMsg", "Receivable charge recorded.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/farmers";
    }

    @PostMapping("/farmers/charges/{id}/pay")
    public String payCharge(@PathVariable Long id,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paymentDate,
                            @RequestParam BigDecimal amount,
                            @RequestParam(defaultValue = "CASH") String paymentMethod,
                            @RequestParam(required = false) String referenceNo,
                            @RequestParam(required = false) String notes,
                            RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            farmerService.recordCustomerPayment(biz, user, id, paymentDate, amount, paymentMethod, referenceNo, notes);
            ra.addFlashAttribute("successMsg", "Payment collected and applied against existing charge.");
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
        }
        return "redirect:/farmers";
    }
}
