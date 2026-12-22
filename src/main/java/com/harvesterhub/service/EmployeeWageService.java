package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Employee;
import com.harvesterhub.entity.Expense;
import com.harvesterhub.entity.ExpenseCategory;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WageEntry;
import com.harvesterhub.entity.WagePayment;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.AllocationMode;
import com.harvesterhub.entity.enums.ClosingStatus;
import com.harvesterhub.entity.enums.EmployeeRoleType;
import com.harvesterhub.entity.enums.EmploymentStatus;
import com.harvesterhub.entity.enums.PayerType;
import com.harvesterhub.entity.enums.PaymentDirection;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.entity.enums.WageStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.EmployeeRepository;
import com.harvesterhub.repository.ExpenseCategoryRepository;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WageEntryRepository;
import com.harvesterhub.repository.WagePaymentRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Manages drivers, helpers, wage accrual entries (separate from payments),
 * and wage payments recorded into the Business Cash Ledger.
 */
@Service
public class EmployeeWageService {

    private final EmployeeRepository employeeRepository;
    private final WageEntryRepository wageEntryRepository;
    private final WagePaymentRepository wagePaymentRepository;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final PaymentRepository paymentRepository;
    private final PeriodClosingRepository closingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public EmployeeWageService(EmployeeRepository employeeRepository,
                               WageEntryRepository wageEntryRepository,
                               WagePaymentRepository wagePaymentRepository,
                               MachineRepository machineRepository,
                               WorkEntryRepository workEntryRepository,
                               ExpenseRepository expenseRepository,
                               ExpenseCategoryRepository categoryRepository,
                               PaymentRepository paymentRepository,
                               PeriodClosingRepository closingRepository,
                               UserRepository userRepository,
                               AuditService auditService) {
        this.employeeRepository = employeeRepository;
        this.wageEntryRepository = wageEntryRepository;
        this.wagePaymentRepository = wagePaymentRepository;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentRepository = paymentRepository;
        this.closingRepository = closingRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<Employee> listEmployees(Long businessId) {
        return employeeRepository.findByBusinessIdOrderByFullNameAsc(businessId);
    }

    public Employee getForBusiness(Long employeeId, Long businessId) {
        return employeeRepository.findByIdAndBusinessId(employeeId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found in this business."));
    }

    @Transactional
    public Employee createEmployee(Business business, User actor, String fullName, EmployeeRoleType roleType,
                                   String phone, String address, String licenseNumber, LocalDate licenseExpiry,
                                   LocalDate joiningDate, BigDecimal defaultDailyWage, String linkEmail, String notes) {
        Employee e = new Employee();
        e.setBusiness(business);
        e.setFullName(fullName.trim());
        e.setRoleType(roleType != null ? roleType : EmployeeRoleType.DRIVER);
        e.setPhone(phone);
        e.setAddress(address);
        e.setLicenseNumber(licenseNumber);
        e.setLicenseExpiry(licenseExpiry);
        e.setJoiningDate(joiningDate != null ? joiningDate : LocalDate.now());
        e.setDefaultDailyWage(MoneyUtils.money(defaultDailyWage));
        e.setStatus(EmploymentStatus.ACTIVE);
        e.setNotes(notes);
        if (linkEmail != null && !linkEmail.isBlank()) {
            userRepository.findByEmailIgnoreCase(linkEmail.trim()).ifPresent(e::setUser);
        }
        Employee saved = employeeRepository.save(e);
        auditService.record(business.getId(), actor, "EMPLOYEE_CREATED", "Employee", saved.getId(),
                "Added " + saved.getRoleType().name().toLowerCase(), "name=" + saved.getFullName());
        return saved;
    }

    @Transactional
    public WageEntry recordWageEntry(Business business, User actor, Long employeeId, Long machineId,
                                     Long workEntryId, LocalDate workDate, BigDecimal wageEarned,
                                     BigDecimal adjustments, String notes) {
        BigDecimal earned = MoneyUtils.money(wageEarned);
        BigDecimal adj = MoneyUtils.money(adjustments);
        if (earned.add(adj).compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessRuleException("Total payable wage cannot be negative.");
        }
        LocalDate date = workDate != null ? workDate : LocalDate.now();
        if (closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, date, date)) {
            throw new BusinessRuleException("Cannot record wages inside a closed period.");
        }

        Employee emp = getForBusiness(employeeId, business.getId());
        Machine machine = machineId != null
                ? machineRepository.findByIdAndBusinessId(machineId, business.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Machine not found."))
                : null;
        WorkEntry workEntry = workEntryId != null
                ? workEntryRepository.findByIdAndBusinessId(workEntryId, business.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("Work entry not found."))
                : null;

        WageEntry entry = new WageEntry();
        entry.setBusiness(business);
        entry.setEmployee(emp);
        entry.setMachine(machine);
        entry.setWorkEntry(workEntry);
        entry.setWorkDate(date);
        entry.setWageEarned(earned);
        entry.setAdjustments(adj);
        entry.setAmountPaid(MoneyUtils.ZERO);
        // Never mark wages paid automatically when entered!
        entry.setStatus(WageStatus.CONFIRMED);
        entry.setNotes(notes);
        entry.setCreatedBy(actor);
        WageEntry saved = wageEntryRepository.save(entry);

        // Recognize ONE operating expense linked via source_wage_entry_id (accrual basis)
        String catCode = emp.getRoleType() == EmployeeRoleType.DRIVER ? "DRIVER_WAGE" : "HELPER_WAGE";
        ExpenseCategory cat = categoryRepository.findByCode(catCode)
                .orElseThrow(() -> new BusinessRuleException(catCode + " expense category missing."));
        Expense exp = new Expense();
        exp.setBusiness(business);
        exp.setMachine(machine);
        exp.setWorkEntry(workEntry);
        exp.setPartnership(machine != null ? machine.getPartnership() : null);
        exp.setCategory(cat);
        exp.setExpenseDate(date);
        exp.setAmount(saved.getTotalPayable());
        exp.setPaidAmount(MoneyUtils.ZERO);
        exp.setPaymentStatus(PaymentStatus.UNPAID);
        exp.setPayerType(PayerType.BUSINESS);
        exp.setAllocationMode(machine != null && machine.getPartnership() != null
                ? AllocationMode.EXPENSE_RATIO : AllocationMode.BUSINESS_ONLY);
        exp.setDescription(emp.getRoleType().name() + " wage — " + emp.getFullName() + " (" + date + ")");
        exp.setSourceWageEntry(saved);
        exp.setCreatedBy(actor);
        expenseRepository.save(exp);

        auditService.record(business.getId(), actor, "WAGE_RECORDED", "WageEntry", saved.getId(),
                "Recorded unpaid wage obligation", "employee=" + emp.getFullName() + ", amount=" + saved.getTotalPayable());
        return saved;
    }

    @Transactional
    public WagePayment recordWagePayment(Business business, User actor, Long wageEntryId,
                                         LocalDate paymentDate, BigDecimal amount,
                                         String paymentMethod, String referenceNo, String notes) {
        BigDecimal amt = MoneyUtils.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Wage payment amount must be positive.");
        }
        WageEntry entry = wageEntryRepository.findByIdAndBusinessId(wageEntryId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Wage entry not found."));
        BigDecimal remaining = entry.getOutstandingBalance();
        if (amt.compareTo(remaining) > 0) {
            throw new BusinessRuleException("Payment exceeds outstanding wage balance of ₹" + remaining.toPlainString() + ".");
        }
        LocalDate date = paymentDate != null ? paymentDate : LocalDate.now();

        WagePayment wp = new WagePayment();
        wp.setBusiness(business);
        wp.setEmployee(entry.getEmployee());
        wp.setWageEntry(entry);
        wp.setPaymentDate(date);
        wp.setAmount(amt);
        wp.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod : "CASH");
        wp.setReferenceNo(referenceNo);
        wp.setNotes(notes);
        wp.setRecordedBy(actor);
        WagePayment saved = wagePaymentRepository.save(wp);

        BigDecimal newPaid = MoneyUtils.safeAdd(entry.getAmountPaid(), amt);
        entry.setAmountPaid(newPaid);
        entry.setStatus(newPaid.compareTo(entry.getTotalPayable()) >= 0 ? WageStatus.PAID : WageStatus.PARTIAL);
        wageEntryRepository.save(entry);

        // Sync linked expense paid amount without duplicating expense!
        expenseRepository.findBySourceWageEntryId(entry.getId()).ifPresent(exp -> {
            BigDecimal expPaid = MoneyUtils.safeAdd(exp.getPaidAmount(), amt);
            exp.setPaidAmount(expPaid.min(exp.getAmount()));
            exp.setPaymentStatus(expPaid.compareTo(exp.getAmount()) >= 0 ? PaymentStatus.PAID : PaymentStatus.PARTIAL);
            expenseRepository.save(exp);
        });

        // Cash ledger outflow
        Payment cashOut = new Payment();
        cashOut.setBusiness(business);
        cashOut.setDirection(PaymentDirection.OUT);
        cashOut.setPaymentType("WAGE_PAYMENT");
        cashOut.setPaymentDate(date);
        cashOut.setAmount(amt);
        cashOut.setPaymentMethod(wp.getPaymentMethod());
        cashOut.setPayerOrPayee(entry.getEmployee().getFullName());
        cashOut.setReferenceNo(referenceNo);
        cashOut.setNotes("Wage payment for entry #" + entry.getId());
        cashOut.setRecordedBy(actor);
        paymentRepository.save(cashOut);

        auditService.record(business.getId(), actor, "WAGE_PAID", "WagePayment", saved.getId(),
                "Paid wage to " + entry.getEmployee().getFullName(), "amount=" + amt);
        return saved;
    }

    public List<WageEntry> listWageEntries(Long businessId) {
        return wageEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(businessId);
    }

    public List<WagePayment> listWagePayments(Long businessId) {
        return wagePaymentRepository.findByBusinessIdOrderByPaymentDateDescIdDesc(businessId);
    }

    public List<WageEntry> listWagesForUser(Long userId) {
        List<Employee> linked = employeeRepository.findByUserId(userId);
        if (linked.isEmpty()) return List.of();
        List<Long> ids = linked.stream().map(Employee::getId).toList();
        return wageEntryRepository.findByEmployeeIdInOrderByWorkDateDescIdDesc(ids);
    }

    public BigDecimal totalOutstandingWages(Long businessId) {
        return wageEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(businessId).stream()
                .filter(w -> w.getStatus() != WageStatus.CANCELLED)
                .map(WageEntry::getOutstandingBalance)
                .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
    }
}
