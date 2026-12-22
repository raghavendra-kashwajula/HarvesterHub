package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Expense;
import com.harvesterhub.entity.ExpenseCategory;
import com.harvesterhub.entity.FuelConsumption;
import com.harvesterhub.entity.FuelPurchase;
import com.harvesterhub.entity.FuelStockMovement;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.PartnerSettlementEntry;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.AllocationMode;
import com.harvesterhub.entity.enums.FuelMovementType;
import com.harvesterhub.entity.enums.PayerType;
import com.harvesterhub.entity.enums.PaymentDirection;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.entity.enums.SettlementEntryType;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.ExpenseCategoryRepository;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.FuelConsumptionRepository;
import com.harvesterhub.repository.FuelPurchaseRepository;
import com.harvesterhub.repository.FuelStockMovementRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PartnerSettlementEntryRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.repository.UserRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import com.harvesterhub.entity.enums.ClosingStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fuel inventory and expense accounting using Weighted-Average Cost valuation.
 * Purchases add stock & record cash outflow (never operating expense).
 * Consumptions deduct stock & recognize ONE Diesel operating expense at weighted-average cost.
 */
@Service
public class FuelService {

    private final FuelPurchaseRepository purchaseRepository;
    private final FuelConsumptionRepository consumptionRepository;
    private final FuelStockMovementRepository movementRepository;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final PaymentRepository paymentRepository;
    private final PartnershipMemberRepository memberRepository;
    private final PartnerSettlementEntryRepository settlementRepository;
    private final PeriodClosingRepository closingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public FuelService(FuelPurchaseRepository purchaseRepository,
                       FuelConsumptionRepository consumptionRepository,
                       FuelStockMovementRepository movementRepository,
                       MachineRepository machineRepository,
                       WorkEntryRepository workEntryRepository,
                       ExpenseRepository expenseRepository,
                       ExpenseCategoryRepository categoryRepository,
                       PaymentRepository paymentRepository,
                       PartnershipMemberRepository memberRepository,
                       PartnerSettlementEntryRepository settlementRepository,
                       PeriodClosingRepository closingRepository,
                       UserRepository userRepository,
                       AuditService auditService) {
        this.purchaseRepository = purchaseRepository;
        this.consumptionRepository = consumptionRepository;
        this.movementRepository = movementRepository;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentRepository = paymentRepository;
        this.memberRepository = memberRepository;
        this.settlementRepository = settlementRepository;
        this.closingRepository = closingRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public record StockSnapshot(BigDecimal balanceLitres, BigDecimal balanceValue, BigDecimal avgCostPerLitre) {}

    public StockSnapshot currentStock(Long businessId) {
        return movementRepository.findTopByBusinessIdOrderByIdDesc(businessId)
                .map(m -> {
                    BigDecimal avg = m.getBalanceLitres().compareTo(BigDecimal.ZERO) > 0
                            ? m.getBalanceValue().divide(m.getBalanceLitres(), MoneyUtils.UNIT_COST_SCALE, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO.setScale(MoneyUtils.UNIT_COST_SCALE, RoundingMode.HALF_UP);
                    return new StockSnapshot(m.getBalanceLitres(), m.getBalanceValue(), avg);
                })
                .orElse(new StockSnapshot(
                        MoneyUtils.quantity(BigDecimal.ZERO),
                        MoneyUtils.ZERO,
                        MoneyUtils.unitCost(BigDecimal.ZERO)));
    }

    @Transactional
    public FuelPurchase recordPurchase(Business business, User actor, LocalDate purchaseDate,
                                       Long machineId, BigDecimal quantityLitres, BigDecimal totalCost,
                                       String supplier, String invoiceRef, PayerType payerType,
                                       Long actualPayerUserId, PaymentStatus paymentStatus, String notes) {
        BigDecimal qty = MoneyUtils.quantity(quantityLitres);
        BigDecimal cost = MoneyUtils.money(totalCost);
        if (qty.compareTo(BigDecimal.ZERO) <= 0 || cost.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Quantity and total cost must be positive.");
        }
        LocalDate date = purchaseDate != null ? purchaseDate : LocalDate.now();
        BigDecimal ppl = cost.divide(qty, MoneyUtils.UNIT_COST_SCALE, RoundingMode.HALF_UP);

        FuelPurchase fp = new FuelPurchase();
        fp.setBusiness(business);
        if (machineId != null) {
            fp.setMachine(machineRepository.findByIdAndBusinessId(machineId, business.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Machine not found.")));
        }
        fp.setPurchaseDate(date);
        fp.setQuantityLitres(qty);
        fp.setPricePerLitre(ppl);
        fp.setTotalCost(cost);
        fp.setSupplier(supplier);
        fp.setInvoiceRef(invoiceRef);
        fp.setPayerType(payerType != null ? payerType : PayerType.BUSINESS);
        fp.setPaymentStatus(paymentStatus != null ? paymentStatus : PaymentStatus.PAID);
        if (actualPayerUserId != null) {
            fp.setActualPayerUser(userRepository.findById(actualPayerUserId).orElse(null));
        }
        fp.setNotes(notes);
        fp.setCreatedBy(actor);
        FuelPurchase saved = purchaseRepository.save(fp);

        // Update weighted-average stock ledger
        StockSnapshot prev = currentStock(business.getId());
        BigDecimal newLitres = MoneyUtils.quantity(prev.balanceLitres().add(qty));
        BigDecimal newValue = MoneyUtils.safeAdd(prev.balanceValue(), cost);

        FuelStockMovement mov = new FuelStockMovement();
        mov.setBusiness(business);
        mov.setMovementDate(date);
        mov.setMovementType(FuelMovementType.PURCHASE);
        mov.setQuantityLitres(qty);
        mov.setUnitCost(ppl);
        mov.setValueDelta(cost);
        mov.setBalanceLitres(newLitres);
        mov.setBalanceValue(newValue);
        mov.setReferenceType("FUEL_PURCHASE");
        mov.setReferenceId(saved.getId());
        mov.setNotes(supplier != null ? "Purchase from " + supplier : "Fuel purchase");
        movementRepository.save(mov);

        // Cash ledger outflow if paid (does NOT create an operating expense yet — avoids double counting!)
        if (saved.getPaymentStatus() == PaymentStatus.PAID) {
            if (saved.getPayerType() == PayerType.BUSINESS) {
                Payment cashOut = new Payment();
                cashOut.setBusiness(business);
                cashOut.setDirection(PaymentDirection.OUT);
                cashOut.setPaymentType("FUEL_PURCHASE");
                cashOut.setPaymentDate(date);
                cashOut.setAmount(cost);
                cashOut.setPaymentMethod("CASH");
                cashOut.setPayerOrPayee(supplier != null ? supplier : "Fuel supplier");
                cashOut.setReferenceNo(invoiceRef);
                cashOut.setNotes("Diesel purchase " + qty + " L");
                cashOut.setRecordedBy(actor);
                paymentRepository.save(cashOut);
            } else if (saved.getPayerType() == PayerType.PARTNER && saved.getActualPayerUser() != null
                    && saved.getMachine() != null && saved.getMachine().getPartnership() != null) {
                Partnership p = saved.getMachine().getPartnership();
                PartnerSettlementEntry credit = new PartnerSettlementEntry();
                credit.setPartnership(p);
                credit.setBusiness(business);
                credit.setPartnerUser(saved.getActualPayerUser());
                credit.setEntryDate(date);
                credit.setEntryType(SettlementEntryType.PERSONAL_PAYMENT);
                credit.setAmountSigned(cost);
                credit.setSourceType("FUEL_PURCHASE");
                credit.setSourceId(saved.getId());
                credit.setDescription("Paid fuel purchase #" + saved.getId() + " (" + qty + " L)");
                credit.setAgreementVersionNo(p.getCurrentVersionNo());
                credit.setCreatedBy(actor);
                settlementRepository.save(credit);
            }
        }

        auditService.record(business.getId(), actor, "FUEL_PURCHASED", "FuelPurchase", saved.getId(),
                "Recorded diesel stock purchase", "qty=" + qty + "L, total=" + cost + ", ppl=" + ppl);
        return saved;
    }

    @Transactional
    public FuelConsumption recordConsumption(Business business, User actor, LocalDate consumptionDate,
                                             Long machineId, Long workEntryId, BigDecimal quantityLitres,
                                             BigDecimal operatingHours, String notes) {
        BigDecimal qty = MoneyUtils.quantity(quantityLitres);
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Consumed quantity must be greater than zero.");
        }
        LocalDate date = consumptionDate != null ? consumptionDate : LocalDate.now();
        if (closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, date, date)) {
            throw new BusinessRuleException("Cannot record fuel consumption in a closed period.");
        }

        StockSnapshot stock = currentStock(business.getId());
        if (qty.compareTo(stock.balanceLitres()) > 0) {
            throw new BusinessRuleException("Insufficient fuel stock (" + stock.balanceLitres() + " L available). Record a fuel purchase first.");
        }

        Machine machine = machineRepository.findByIdAndBusinessId(machineId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found."));
        WorkEntry workEntry = null;
        if (workEntryId != null) {
            workEntry = workEntryRepository.findByIdAndBusinessId(workEntryId, business.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Work entry not found."));
        }

        BigDecimal unitCost = stock.avgCostPerLitre();
        BigDecimal recognizedCost = MoneyUtils.multiply(qty, unitCost);
        // If consuming exact remaining balance, recognize exact remaining value to prevent residual rounding drift
        if (qty.compareTo(stock.balanceLitres()) == 0) {
            recognizedCost = stock.balanceValue();
        }

        FuelConsumption fc = new FuelConsumption();
        fc.setBusiness(business);
        fc.setMachine(machine);
        fc.setWorkEntry(workEntry);
        fc.setConsumptionDate(date);
        fc.setQuantityLitres(qty);
        fc.setUnitCostApplied(unitCost);
        fc.setTotalCostRecognized(recognizedCost);
        fc.setOperatingHours(operatingHours);
        fc.setNotes(notes);
        fc.setRecordedBy(actor);
        FuelConsumption saved = consumptionRepository.save(fc);

        BigDecimal newLitres = MoneyUtils.quantity(stock.balanceLitres().subtract(qty));
        BigDecimal newValue = MoneyUtils.safeSubtract(stock.balanceValue(), recognizedCost).max(MoneyUtils.ZERO);

        FuelStockMovement mov = new FuelStockMovement();
        mov.setBusiness(business);
        mov.setMovementDate(date);
        mov.setMovementType(FuelMovementType.CONSUMPTION);
        mov.setQuantityLitres(qty.negate());
        mov.setUnitCost(unitCost);
        mov.setValueDelta(recognizedCost.negate());
        mov.setBalanceLitres(newLitres);
        mov.setBalanceValue(newValue);
        mov.setReferenceType("FUEL_CONSUMPTION");
        mov.setReferenceId(saved.getId());
        mov.setNotes("Consumed by " + machine.getMachineName());
        movementRepository.save(mov);

        // Recognize ONE Diesel operating expense in Operations Ledger (linked uniquely via source_fuel_consumption_id)
        ExpenseCategory dieselCat = categoryRepository.findByCode("DIESEL")
                .orElseThrow(() -> new BusinessRuleException("DIESEL expense category missing."));
        Expense exp = new Expense();
        exp.setBusiness(business);
        exp.setMachine(machine);
        exp.setWorkEntry(workEntry);
        exp.setPartnership(machine.getPartnership());
        exp.setCategory(dieselCat);
        exp.setExpenseDate(date);
        exp.setAmount(recognizedCost);
        exp.setPaidAmount(recognizedCost);
        exp.setPaymentStatus(PaymentStatus.PAID);
        exp.setPayerType(PayerType.BUSINESS);
        exp.setAllocationMode(machine.getPartnership() != null ? AllocationMode.EXPENSE_RATIO : AllocationMode.BUSINESS_ONLY);
        exp.setDescription("Diesel consumed by " + machine.getMachineName() + " (" + qty + " L @ ₹" + unitCost + ")");
        exp.setSourceFuelConsumption(saved);
        exp.setCreatedBy(actor);
        Expense savedExp = expenseRepository.save(exp);

        // Allocate expense share to active partnership members if machine belongs to a partnership
        if (machine.getPartnership() != null) {
            List<PartnershipMember> activeMembers = memberRepository
                    .findByPartnershipIdAndStatus(machine.getPartnership().getId(), "ACTIVE");
            if (!activeMembers.isEmpty()) {
                Map<Long, BigDecimal> pctMap = new LinkedHashMap<>();
                for (PartnershipMember m : activeMembers) {
                    pctMap.put(m.getUser().getId(), m.getExpenseSharePct());
                }
                Map<Long, BigDecimal> shares = MoneyUtils.splitByPercentages(recognizedCost, pctMap);
                for (PartnershipMember m : activeMembers) {
                    BigDecimal share = shares.getOrDefault(m.getUser().getId(), MoneyUtils.ZERO);
                    if (share.compareTo(BigDecimal.ZERO) > 0) {
                        PartnerSettlementEntry entry = new PartnerSettlementEntry();
                        entry.setPartnership(machine.getPartnership());
                        entry.setBusiness(business);
                        entry.setPartnerUser(m.getUser());
                        entry.setEntryDate(date);
                        entry.setEntryType(SettlementEntryType.EXPENSE_ALLOCATION);
                        entry.setAmountSigned(share.negate());
                        entry.setSourceType("EXPENSE");
                        entry.setSourceId(savedExp.getId());
                        entry.setDescription("Diesel allocation (" + qty + " L): " + machine.getMachineName());
                        entry.setAgreementVersionNo(machine.getPartnership().getCurrentVersionNo());
                        entry.setCreatedBy(actor);
                        settlementRepository.save(entry);
                    }
                }
            }
        }

        auditService.record(business.getId(), actor, "FUEL_CONSUMED", "FuelConsumption", saved.getId(),
                "Consumed diesel and recognized expense", "machine=" + machine.getMachineName() + ", qty=" + qty + "L, cost=" + recognizedCost);
        return saved;
    }

    public List<FuelPurchase> listPurchases(Long businessId) {
        return purchaseRepository.findByBusinessIdOrderByPurchaseDateDescIdDesc(businessId);
    }

    public List<FuelConsumption> listConsumptions(Long businessId) {
        return consumptionRepository.findByBusinessIdOrderByConsumptionDateDescIdDesc(businessId);
    }

    public List<FuelStockMovement> listMovements(Long businessId) {
        return movementRepository.findByBusinessIdOrderByMovementDateDescIdDesc(businessId);
    }
}
