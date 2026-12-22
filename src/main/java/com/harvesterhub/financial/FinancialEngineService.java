package com.harvesterhub.financial;

import com.harvesterhub.entity.CustomerCharge;
import com.harvesterhub.entity.Expense;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.PartnerSettlementEntry;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.enums.ChargeStatus;
import com.harvesterhub.entity.enums.PaymentDirection;
import com.harvesterhub.entity.enums.SettlementEntryType;
import com.harvesterhub.repository.CustomerChargeRepository;
import com.harvesterhub.repository.ExpenseRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PartnerSettlementEntryRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authoritative Three-Ledger Financial Calculation Engine.
 * Strictly separates:
 * 1. Operations Ledger (accrual: income earned, operating expenses incurred, operating profit)
 * 2. Cash Flow Ledger (cash inflows, cash outflows, net cash flow)
 * 3. Partnership Settlement Ledger (positive = business owes partner, negative = partner owes business)
 */
@Service
@Transactional(readOnly = true)
public class FinancialEngineService {

    public record PeriodSummary(
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal incomeEarned,
            BigDecimal operatingExpenses,
            BigDecimal operatingProfit,
            BigDecimal cashInflow,
            BigDecimal cashOutflow,
            BigDecimal netCashFlow,
            Map<String, BigDecimal> expensesByCategory
    ) {}

    public record MachineProfitRow(
            Machine machine,
            long workCount,
            BigDecimal incomeEarned,
            BigDecimal operatingExpenses,
            BigDecimal operatingProfit
    ) {}

    public record MonthlyTrendPoint(
            String label,
            BigDecimal income,
            BigDecimal expenses,
            BigDecimal profit
    ) {}

    public record PartnerStatement(
            PartnershipMember member,
            BigDecimal openingBalance,
            BigDecimal contributions,
            BigDecimal personalPayments,
            BigDecimal expenseAllocations,
            BigDecimal profitAllocations,
            BigDecimal reimbursementsPaid,
            BigDecimal distributionsPaid,
            BigDecimal adjustments,
            BigDecimal closingBalance,
            List<PartnerSettlementEntry> entries
    ) {}

    private final CustomerChargeRepository chargeRepository;
    private final ExpenseRepository expenseRepository;
    private final PaymentRepository paymentRepository;
    private final MachineRepository machineRepository;
    private final WorkEntryRepository workEntryRepository;
    private final PartnershipMemberRepository memberRepository;
    private final PartnerSettlementEntryRepository settlementRepository;

    public FinancialEngineService(CustomerChargeRepository chargeRepository,
                                  ExpenseRepository expenseRepository,
                                  PaymentRepository paymentRepository,
                                  MachineRepository machineRepository,
                                  WorkEntryRepository workEntryRepository,
                                  PartnershipMemberRepository memberRepository,
                                  PartnerSettlementEntryRepository settlementRepository) {
        this.chargeRepository = chargeRepository;
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.machineRepository = machineRepository;
        this.workEntryRepository = workEntryRepository;
        this.memberRepository = memberRepository;
        this.settlementRepository = settlementRepository;
    }

    @Transactional(readOnly = true)
public PeriodSummary computePeriodSummary(Long businessId, LocalDate start, LocalDate end) {
        List<CustomerCharge> charges = chargeRepository
                .findByBusinessIdAndChargeDateBetweenOrderByChargeDateDesc(businessId, start, end);
        BigDecimal incomeEarned = charges.stream()
                .filter(c -> c.getStatus() != ChargeStatus.VOID)
                .map(CustomerCharge::getAmount)
                .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);

        List<Expense> expenses = expenseRepository
                .findByBusinessIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(businessId, start, end);
        BigDecimal totalExpenses = MoneyUtils.ZERO;
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        for (Expense e : expenses) {
            totalExpenses = MoneyUtils.safeAdd(totalExpenses, e.getAmount());
            String catName = e.getCategory().getName();
            byCategory.put(catName, MoneyUtils.safeAdd(byCategory.getOrDefault(catName, MoneyUtils.ZERO), e.getAmount()));
        }

        List<Payment> payments = paymentRepository
                .findByBusinessIdAndPaymentDateBetweenOrderByPaymentDateDescIdDesc(businessId, start, end);
        BigDecimal cashIn = payments.stream()
                .filter(p -> p.getDirection() == PaymentDirection.IN)
                .map(Payment::getAmount)
                .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
        BigDecimal cashOut = payments.stream()
                .filter(p -> p.getDirection() == PaymentDirection.OUT)
                .map(Payment::getAmount)
                .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);

        return new PeriodSummary(
                start, end,
                incomeEarned,
                totalExpenses,
                MoneyUtils.safeSubtract(incomeEarned, totalExpenses),
                cashIn,
                cashOut,
                MoneyUtils.safeSubtract(cashIn, cashOut),
                byCategory
        );
    }

    public PeriodSummary computeAllTimeSummary(Long businessId) {
        return computePeriodSummary(businessId, LocalDate.of(2000, 1, 1), LocalDate.of(2100, 12, 31));
    }

    public List<MonthlyTrendPoint> computeMonthlyTrend(Long businessId, int months) {
        YearMonth current = YearMonth.now();
        List<MonthlyTrendPoint> points = new ArrayList<>();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            PeriodSummary ps = computePeriodSummary(businessId, ym.atDay(1), ym.atEndOfMonth());
            String label = ym.getMonth().name().substring(0, 1)
                    + ym.getMonth().name().substring(1, 3).toLowerCase() + " " + (ym.getYear() % 100);
            points.add(new MonthlyTrendPoint(label, ps.incomeEarned(), ps.operatingExpenses(), ps.operatingProfit()));
        }
        return points;
    }

    public List<MachineProfitRow> computeProfitByMachine(Long businessId) {
        List<Machine> machines = machineRepository.findByBusinessIdOrderByMachineNameAsc(businessId);
        List<MachineProfitRow> rows = new ArrayList<>();
        for (Machine m : machines) {
            var works = workEntryRepository.findByMachineIdOrderByWorkDateDescIdDesc(m.getId());
            BigDecimal income = works.stream()
                    .filter(w -> w.getWorkStatus() != com.harvesterhub.entity.enums.WorkStatus.CANCELLED)
                    .map(w -> w.getCalculatedCharge())
                    .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
            BigDecimal expenses = expenseRepository.findByMachineIdOrderByExpenseDateDescIdDesc(m.getId()).stream()
                    .map(Expense::getAmount)
                    .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
            rows.add(new MachineProfitRow(m, works.size(), income, expenses, MoneyUtils.safeSubtract(income, expenses)));
        }
        return rows;
    }

    /**
     * Computes deterministic partner statement directly from underlying settlement ledger entries.
     * Sign convention:
     * + = Business owes partner
     * - = Partner owes business
     */
    public List<PartnerStatement> computePartnershipStatements(Long partnershipId) {
        List<PartnershipMember> members = memberRepository.findByPartnershipIdOrderByIdAsc(partnershipId);
        List<PartnerStatement> statements = new ArrayList<>();
        for (PartnershipMember member : members) {
            List<PartnerSettlementEntry> entries = settlementRepository
                    .findByPartnershipIdAndPartnerUserIdOrderByEntryDateAscIdAsc(partnershipId, member.getUser().getId());
            BigDecimal opening = MoneyUtils.money(member.getOpeningBalance());
            BigDecimal contributions = MoneyUtils.ZERO;
            BigDecimal personalPayments = MoneyUtils.ZERO;
            BigDecimal expenseAllocs = MoneyUtils.ZERO;
            BigDecimal profitAllocs = MoneyUtils.ZERO;
            BigDecimal reimbursements = MoneyUtils.ZERO;
            BigDecimal distributions = MoneyUtils.ZERO;
            BigDecimal adjustments = MoneyUtils.ZERO;
            BigDecimal running = opening;

            for (PartnerSettlementEntry e : entries) {
                BigDecimal val = MoneyUtils.money(e.getAmountSigned());
                running = MoneyUtils.safeAdd(running, val);
                SettlementEntryType t = e.getEntryType();
                if (t == SettlementEntryType.CONTRIBUTION) contributions = MoneyUtils.safeAdd(contributions, val);
                else if (t == SettlementEntryType.PERSONAL_PAYMENT) personalPayments = MoneyUtils.safeAdd(personalPayments, val);
                else if (t == SettlementEntryType.EXPENSE_ALLOCATION) expenseAllocs = MoneyUtils.safeAdd(expenseAllocs, val.abs());
                else if (t == SettlementEntryType.PROFIT_ALLOCATION) profitAllocs = MoneyUtils.safeAdd(profitAllocs, val);
                else if (t == SettlementEntryType.REIMBURSEMENT_PAID) reimbursements = MoneyUtils.safeAdd(reimbursements, val.abs());
                else if (t == SettlementEntryType.DISTRIBUTION_PAID) distributions = MoneyUtils.safeAdd(distributions, val.abs());
                else if (t == SettlementEntryType.ADJUSTMENT) adjustments = MoneyUtils.safeAdd(adjustments, val);
            }

            statements.add(new PartnerStatement(
                    member, opening, contributions, personalPayments,
                    expenseAllocs, profitAllocs, reimbursements, distributions,
                    adjustments, running, entries
            ));
        }
        return statements;
    }

    public LocalDate financialYearStart(LocalDate refDate, int fyStartMonth) {
        int m = Math.min(12, Math.max(1, fyStartMonth));
        if (refDate.getMonthValue() >= m) {
            return LocalDate.of(refDate.getYear(), m, 1);
        }
        return LocalDate.of(refDate.getYear() - 1, m, 1);
    }
}
