package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Expense;
import com.harvesterhub.entity.ExpenseCategory;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.PartnerSettlementEntry;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.AllocationMode;
import com.harvesterhub.entity.enums.ClosingStatus;
import com.harvesterhub.entity.enums.PayerType;
import com.harvesterhub.entity.enums.PaymentDirection;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.entity.enums.SettlementEntryType;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.ExpenseCategoryRepository;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PartnerSettlementEntryRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Handles operating expenses and payment movements while enforcing the critical
 * Payer vs Allocation rule: ONE expense record, separate allocated shares, and
 * credit to the actual partner who paid personally.
 */
@Service
public class ExpensePaymentService {

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final PaymentRepository paymentRepository;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final PartnershipRepository partnershipRepository;
    private final PartnershipMemberRepository memberRepository;
    private final PartnerSettlementEntryRepository settlementRepository;
    private final PeriodClosingRepository closingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public ExpensePaymentService(ExpenseRepository expenseRepository,
                                 ExpenseCategoryRepository categoryRepository,
                                 PaymentRepository paymentRepository,
                                 MachineRepository machineRepository,
                                 WorkEntryRepository workEntryRepository,
                                 PartnershipRepository partnershipRepository,
                                 PartnershipMemberRepository memberRepository,
                                 PartnerSettlementEntryRepository settlementRepository,
                                 PeriodClosingRepository closingRepository,
                                 UserRepository userRepository,
                                 AuditService auditService) {
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentRepository = paymentRepository;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.partnershipRepository = partnershipRepository;
        this.memberRepository = memberRepository;
        this.settlementRepository = settlementRepository;
        this.closingRepository = closingRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public List<ExpenseCategory> listCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }

    public List<Expense> listExpenses(Long businessId) {
        return expenseRepository.findByBusinessIdOrderByExpenseDateDescIdDesc(businessId);
    }

    public List<Payment> listPayments(Long businessId) {
        return paymentRepository.findByBusinessIdOrderByPaymentDateDescIdDesc(businessId);
    }

    @Transactional
    public Expense recordExpense(Business business, User actor, LocalDate expenseDate, Long categoryId,
                                 BigDecimal amount, String description, Long machineId, Long workEntryId,
                                 Long partnershipId, PayerType payerType, Long actualPayerUserId,
                                 AllocationMode allocationMode, PaymentStatus paymentStatus,
                                 String receiptRef, String notes) {
        BigDecimal amt = MoneyUtils.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Expense amount must be greater than zero.");
        }
        LocalDate date = expenseDate != null ? expenseDate : LocalDate.now();
        if (closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, date, date)) {
            throw new BusinessRuleException("Cannot record expenses in a closed reporting period.");
        }

        ExpenseCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense category not found."));
        Machine machine = machineId != null
                ? machineRepository.findByIdAndBusinessId(machineId, business.getId()).orElse(null) : null;
        WorkEntry work = workEntryId != null
                ? workEntryRepository.findByIdAndBusinessId(workEntryId, business.getId()).orElse(null) : null;
        Partnership partnership = partnershipId != null
                ? partnershipRepository.findByIdAndBusinessId(partnershipId, business.getId()).orElse(null)
                : (machine != null ? machine.getPartnership() : null);

        User actualPayer = null;
        if (actualPayerUserId != null) {
            actualPayer = userRepository.findById(actualPayerUserId).orElse(null);
        }

        PaymentStatus pStatus = paymentStatus != null ? paymentStatus : PaymentStatus.PAID;
        PayerType pType = payerType != null ? payerType : PayerType.BUSINESS;
        AllocationMode mode = allocationMode != null ? allocationMode
                : (partnership != null ? AllocationMode.EXPENSE_RATIO : AllocationMode.BUSINESS_ONLY);

        Expense exp = new Expense();
        exp.setBusiness(business);
        exp.setCategory(category);
        exp.setMachine(machine);
        exp.setWorkEntry(work);
        exp.setPartnership(partnership);
        exp.setExpenseDate(date);
        exp.setAmount(amt);
        exp.setDescription(description.trim());
        exp.setPayerType(pType);
        exp.setActualPayerUser(actualPayer);
        exp.setAllocationMode(mode);
        exp.setPaymentStatus(pStatus);
        exp.setPaidAmount(pStatus == PaymentStatus.PAID ? amt : MoneyUtils.ZERO);
        exp.setReceiptRef(receiptRef);
        exp.setNotes(notes);
        exp.setCreatedBy(actor);
        Expense saved = expenseRepository.save(exp);

        // Cash Ledger movement ONLY if paid from business cash
        if (pStatus == PaymentStatus.PAID && pType == PayerType.BUSINESS) {
            Payment cashOut = new Payment();
            cashOut.setBusiness(business);
            cashOut.setExpense(saved);
            cashOut.setPartnership(partnership);
            cashOut.setDirection(PaymentDirection.OUT);
            cashOut.setPaymentType("EXPENSE_PAYMENT");
            cashOut.setPaymentDate(date);
            cashOut.setAmount(amt);
            cashOut.setPaymentMethod("CASH");
            cashOut.setPayerOrPayee(category.getName());
            cashOut.setReferenceNo(receiptRef);
            cashOut.setNotes(description);
            cashOut.setRecordedBy(actor);
            paymentRepository.save(cashOut);
        }

        // Partnership Settlement Ledger entries (NEVER duplicates the Expense!)
        if (partnership != null && mode != AllocationMode.BUSINESS_ONLY) {
            List<PartnershipMember> members = memberRepository
                    .findByPartnershipIdAndStatus(partnership.getId(), "ACTIVE");
            if (!members.isEmpty()) {
                Map<Long, BigDecimal> shares;
                if (mode == AllocationMode.EQUAL) {
                    shares = MoneyUtils.splitEqually(amt, members.stream().map(m -> m.getUser().getId()).toList());
                } else if (mode == AllocationMode.PROFIT_RATIO) {
                    Map<Long, BigDecimal> map = new LinkedHashMap<>();
                    members.forEach(m -> map.put(m.getUser().getId(), m.getProfitSharePct()));
                    shares = MoneyUtils.splitByPercentages(amt, map);
                } else {
                    Map<Long, BigDecimal> map = new LinkedHashMap<>();
                    members.forEach(m -> map.put(m.getUser().getId(), m.getExpenseSharePct()));
                    shares = MoneyUtils.splitByPercentages(amt, map);
                }
                for (PartnershipMember m : members) {
                    BigDecimal share = shares.getOrDefault(m.getUser().getId(), MoneyUtils.ZERO);
                    if (share.compareTo(BigDecimal.ZERO) > 0) {
                        PartnerSettlementEntry alloc = new PartnerSettlementEntry();
                        alloc.setPartnership(partnership);
                        alloc.setBusiness(business);
                        alloc.setPartnerUser(m.getUser());
                        alloc.setEntryDate(date);
                        alloc.setEntryType(SettlementEntryType.EXPENSE_ALLOCATION);
                        alloc.setAmountSigned(share.negate());
                        alloc.setSourceType("EXPENSE");
                        alloc.setSourceId(saved.getId());
                        alloc.setDescription("Allocated share of " + category.getName() + ": " + saved.getDescription());
                        alloc.setAgreementVersionNo(partnership.getCurrentVersionNo());
                        alloc.setCreatedBy(actor);
                        settlementRepository.save(alloc);
                    }
                }
            }
            // If a partner paid personally, credit that partner's settlement balance (+amt)
            if (pStatus == PaymentStatus.PAID && pType == PayerType.PARTNER && actualPayer != null) {
                PartnerSettlementEntry credit = new PartnerSettlementEntry();
                credit.setPartnership(partnership);
                credit.setBusiness(business);
                credit.setPartnerUser(actualPayer);
                credit.setEntryDate(date);
                credit.setEntryType(SettlementEntryType.PERSONAL_PAYMENT);
                credit.setAmountSigned(amt);
                credit.setSourceType("EXPENSE");
                credit.setSourceId(saved.getId());
                credit.setDescription("Personally paid " + category.getName() + ": " + saved.getDescription());
                credit.setAgreementVersionNo(partnership.getCurrentVersionNo());
                credit.setCreatedBy(actor);
                settlementRepository.save(credit);
            }
        }

        auditService.record(business.getId(), actor, "EXPENSE_RECORDED", "Expense", saved.getId(),
                "Recorded operating expense",
                "category=" + category.getCode() + ", amount=" + amt + ", payer=" + pType + ", mode=" + mode);
        return saved;
    }

    @Transactional
    public void recordExpensePayment(Business business, User actor, Long expenseId,
                                     LocalDate paymentDate, BigDecimal amount,
                                     String paymentMethod, String referenceNo, String notes) {
        Expense exp = expenseRepository.findByIdAndBusinessId(expenseId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found."));
        BigDecimal amt = MoneyUtils.money(amount);
        BigDecimal remaining = exp.getUnpaidAmount();
        if (amt.compareTo(BigDecimal.ZERO) <= 0 || amt.compareTo(remaining) > 0) {
            throw new BusinessRuleException("Payment must be between ₹0.01 and ₹" + remaining.toPlainString() + ".");
        }
        LocalDate date = paymentDate != null ? paymentDate : LocalDate.now();
        exp.setPaidAmount(MoneyUtils.safeAdd(exp.getPaidAmount(), amt));
        exp.setPaymentStatus(exp.getPaidAmount().compareTo(exp.getAmount()) >= 0 ? PaymentStatus.PAID : PaymentStatus.PARTIAL);
        expenseRepository.save(exp);

        Payment cashOut = new Payment();
        cashOut.setBusiness(business);
        cashOut.setExpense(exp);
        cashOut.setPartnership(exp.getPartnership());
        cashOut.setDirection(PaymentDirection.OUT);
        cashOut.setPaymentType("EXPENSE_PAYMENT");
        cashOut.setPaymentDate(date);
        cashOut.setAmount(amt);
        cashOut.setPaymentMethod(paymentMethod != null ? paymentMethod : "CASH");
        cashOut.setPayerOrPayee(exp.getCategory().getName());
        cashOut.setReferenceNo(referenceNo);
        cashOut.setNotes(notes);
        cashOut.setRecordedBy(actor);
        paymentRepository.save(cashOut);

        auditService.record(business.getId(), actor, "EXPENSE_PAID", "Expense", exp.getId(),
                "Settled expense payment", "amount=" + amt);
    }

    /**
     * Records partner capital contribution (Cash IN, NOT operating income)
     * or partner distribution / reimbursement (Cash OUT, NOT operating expense).
     */
    @Transactional
    public void recordPartnerCashMovement(Business business, User actor, Long partnershipId,
                                          Long partnerUserId, SettlementEntryType type,
                                          LocalDate date, BigDecimal amount,
                                          String paymentMethod, String referenceNo, String description) {
        BigDecimal amt = MoneyUtils.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero.");
        }
        Partnership partnership = partnershipRepository.findByIdAndBusinessId(partnershipId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Partnership not found."));
        User partner = userRepository.findById(partnerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Partner user not found."));
        LocalDate txDate = date != null ? date : LocalDate.now();

        PaymentDirection dir;
        BigDecimal signed;
        String paymentType;
        if (type == SettlementEntryType.CONTRIBUTION) {
            dir = PaymentDirection.IN;
            signed = amt;
            paymentType = "PARTNER_CONTRIBUTION";
        } else if (type == SettlementEntryType.REIMBURSEMENT_PAID) {
            dir = PaymentDirection.OUT;
            signed = amt.negate();
            paymentType = "PARTNER_REIMBURSEMENT";
        } else if (type == SettlementEntryType.DISTRIBUTION_PAID) {
            dir = PaymentDirection.OUT;
            signed = amt.negate();
            paymentType = "PARTNER_DISTRIBUTION";
        } else {
            throw new BusinessRuleException("Unsupported partner cash movement type.");
        }

        Payment cash = new Payment();
        cash.setBusiness(business);
        cash.setPartnership(partnership);
        cash.setDirection(dir);
        cash.setPaymentType(paymentType);
        cash.setPaymentDate(txDate);
        cash.setAmount(amt);
        cash.setPaymentMethod(paymentMethod != null ? paymentMethod : "BANK_TRANSFER");
        cash.setPayerOrPayee(partner.getFullName());
        cash.setReferenceNo(referenceNo);
        cash.setNotes(description);
        cash.setRecordedBy(actor);
        Payment savedCash = paymentRepository.save(cash);

        PartnerSettlementEntry entry = new PartnerSettlementEntry();
        entry.setPartnership(partnership);
        entry.setBusiness(business);
        entry.setPartnerUser(partner);
        entry.setEntryDate(txDate);
        entry.setEntryType(type);
        entry.setAmountSigned(signed);
        entry.setSourceType("PAYMENT");
        entry.setSourceId(savedCash.getId());
        entry.setDescription(description != null && !description.isBlank() ? description : paymentType + " — " + partner.getFullName());
        entry.setAgreementVersionNo(partnership.getCurrentVersionNo());
        entry.setCreatedBy(actor);
        settlementRepository.save(entry);

        auditService.record(business.getId(), actor, paymentType, "PartnerSettlement", partnership.getId(),
                entry.getDescription(), "partner=" + partner.getEmail() + ", amount=" + amt);
    }
}
