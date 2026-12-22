package com.harvesterhub.controller;

import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.MachineStatus;
import com.harvesterhub.entity.enums.RoleName;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import com.harvesterhub.security.AuthorizationService;
import com.harvesterhub.service.AccountService;
import com.harvesterhub.service.MachineService;
import com.harvesterhub.service.PartnershipService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.math.BigDecimal;
import java.time.LocalDate;

@Controller
@RequestMapping("/machines")
public class MachineController {

    private final AuthorizationService authService;
    private final AccountService accountService;
    private final MachineService machineService;
    private final PartnershipService partnershipService;
    private final UserRepository userRepository;
    private final WorkEntryRepository workEntryRepository;
    private final ExpenseRepository expenseRepository;

    public MachineController(AuthorizationService authService,
                             AccountService accountService,
                             MachineService machineService,
                             PartnershipService partnershipService,
                             UserRepository userRepository,
                             WorkEntryRepository workEntryRepository,
                             ExpenseRepository expenseRepository) {
        this.authService = authService;
        this.accountService = accountService;
        this.machineService = machineService;
        this.partnershipService = partnershipService;
        this.userRepository = userRepository;
        this.workEntryRepository = workEntryRepository;
        this.expenseRepository = expenseRepository;
    }

    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) MachineStatus status,
                       Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("machines", machineService.listMachines(biz.getId(), q, status));
        model.addAttribute("statuses", MachineStatus.values());
        model.addAttribute("q", q);
        model.addAttribute("selectedStatus", status);
        return "machines/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        model.addAttribute("machine", new Machine());
        model.addAttribute("statuses", MachineStatus.values());
        model.addAttribute("drivers", userRepository.findAllByRoleName(RoleName.DRIVER));
        model.addAttribute("partnerships", partnershipService.listForBusiness(biz.getId()));
        model.addAttribute("isEdit", false);
        return "machines/form";
    }

    @PostMapping("/new")
    public String create(@RequestParam String machineName,
                         @RequestParam String registrationNumber,
                         @RequestParam(required = false) String make,
                         @RequestParam(required = false) String modelName,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseDate,
                         @RequestParam(required = false) BigDecimal purchasePrice,
                         @RequestParam(defaultValue = "AVAILABLE") MachineStatus currentStatus,
                         @RequestParam(required = false) Long assignedDriverId,
                         @RequestParam(required = false) Long partnershipId,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            Machine m = machineService.createMachine(biz, user, machineName, registrationNumber, make,
                    modelName, purchaseDate, purchasePrice, currentStatus, assignedDriverId, partnershipId, notes);
            ra.addFlashAttribute("successMsg", "Machine registered: " + m.getMachineName());
            return "redirect:/machines/" + m.getId();
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/machines/new";
        }
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        Machine m = machineService.getForBusiness(id, biz.getId());
        var works = workEntryRepository.findByMachineIdOrderByWorkDateDescIdDesc(m.getId());
        var expenses = expenseRepository.findByMachineIdOrderByExpenseDateDescIdDesc(m.getId());
        BigDecimal totalIncome = works.stream().map(w -> w.getCalculatedCharge())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalExpenses = expenses.stream().map(e -> e.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("machine", m);
        model.addAttribute("works", works);
        model.addAttribute("expenses", expenses);
        model.addAttribute("assignments", machineService.getAssignments(m.getId()));
        model.addAttribute("totalIncome", totalIncome);
        model.addAttribute("totalExpenses", totalExpenses);
        model.addAttribute("netProfit", totalIncome.subtract(totalExpenses));
        return "machines/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        Machine m = machineService.getForBusiness(id, biz.getId());
        model.addAttribute("machine", m);
        model.addAttribute("statuses", MachineStatus.values());
        model.addAttribute("drivers", userRepository.findAllByRoleName(RoleName.DRIVER));
        model.addAttribute("partnerships", partnershipService.listForBusiness(biz.getId()));
        model.addAttribute("isEdit", true);
        return "machines/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam String machineName,
                         @RequestParam String registrationNumber,
                         @RequestParam(required = false) String make,
                         @RequestParam(required = false) String modelName,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchaseDate,
                         @RequestParam(required = false) BigDecimal purchasePrice,
                         @RequestParam MachineStatus currentStatus,
                         @RequestParam(required = false) Long assignedDriverId,
                         @RequestParam(required = false) Long partnershipId,
                         @RequestParam(required = false) String notes,
                         RedirectAttributes ra) {
        User user = authService.getCurrentUser();
        Business biz = accountService.getOrCreatePrimaryBusiness(user);
        try {
            machineService.updateMachine(id, biz, user, machineName, registrationNumber, make,
                    modelName, purchaseDate, purchasePrice, currentStatus, assignedDriverId, partnershipId, notes);
            ra.addFlashAttribute("successMsg", "Machine updated.");
            return "redirect:/machines/" + id;
        } catch (BusinessRuleException ex) {
            ra.addFlashAttribute("errorMsg", ex.getMessage());
            return "redirect:/machines/" + id + "/edit";
        }
    }
}
