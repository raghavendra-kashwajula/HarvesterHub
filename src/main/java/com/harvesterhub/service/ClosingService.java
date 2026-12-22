package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.ClosingSnapshotLine;
import com.harvesterhub.entity.PartnerSettlementEntry;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.PartnershipMember;
import com.harvesterhub.entity.PeriodClosing;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.ClosingStatus;
import com.harvesterhub.entity.enums.SettlementEntryType;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.financial.FinancialEngineService;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.ClosingSnapshotLineRepository;
import com.harvesterhub.repository.PartnerSettlementEntryRepository;
import com.harvesterhub.repository.PartnershipMemberRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Freezes a monthly or custom reporting period into an immutable closing snapshot
 * with reproducible calculation totals and optional partner profit allocations.
 */
@Service
public class ClosingService {

    private static final String CALC_RULE_VERSION = "V1.0-THREE-LEDGER";

    private final PeriodClosingRepository closingRepository;
    private final ClosingSnapshotLineRepository lineRepository;
    private final FinancialEngineService financialEngine;
    private final WorkEntryRepository workEntryRepository;
    private final PartnershipRepository partnershipRepository;
    private final PartnershipMemberRepository memberRepository;
    private final PartnerSettlementEntryRepository settlementRepository;
    private final AuditService auditService;

    public ClosingService(PeriodClosingRepository closingRepository,
                          ClosingSnapshotLineRepository lineRepository,
                          FinancialEngineService financialEngine,
                          WorkEntryRepository workEntryRepository,
                          PartnershipRepository partnershipRepository,
                          PartnershipMemberRepository memberRepository,
                          PartnerSettlementEntryRepository settlementRepository,
                          AuditService auditService) {
        this.closingRepository = closingRepository;
        this.lineRepository = lineRepository;
        this.financialEngine = financialEngine;
        this.workEntryRepository = workEntryRepository;
        this.partnershipRepository = partnershipRepository;
        this.memberRepository = memberRepository;
        this.settlementRepository = settlementRepository;
        this.auditService = auditService;
    }

    @Transactional
    public PeriodClosing closePeriod(Business business, User actor, String periodLabel,
                                     LocalDate startDate, LocalDate endDate,
                                     Long partnershipId, boolean postProfitAllocations, String notes) {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BusinessRuleException("Please provide a valid closing date range.");
        }
        if (closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, endDate, startDate)) {
            throw new BusinessRuleException("An overlapping period is already closed.");
        }

        FinancialEngineService.PeriodSummary summary =
                financialEngine.computePeriodSummary(business.getId(), startDate, endDate);

        Partnership partnership = partnershipId != null
                ? partnershipRepository.findByIdAndBusinessId(partnershipId, business.getId()).orElse(null)
                : null;

        PeriodClosing pc = new PeriodClosing();
        pc.setBusiness(business);
        pc.setPartnership(partnership);
        pc.setPeriodLabel(periodLabel.trim());
        pc.setStartDate(startDate);
        pc.setEndDate(endDate);
        pc.setAgreementVersionNo(partnership != null ? partnership.getCurrentVersionNo() : null);
        pc.setCalculationRuleVersion(CALC_RULE_VERSION);
        pc.setTotalIncome(summary.incomeEarned());
        pc.setTotalExpenses(summary.operatingExpenses());
        pc.setOperatingProfit(summary.operatingProfit());
        pc.setCashInflow(summary.cashInflow());
        pc.setCashOutflow(summary.cashOutflow());
        pc.setNetCashFlow(summary.netCashFlow());
        pc.setStatus(ClosingStatus.CLOSED);
        pc.setClosedBy(actor);
        pc.setClosedAt(Instant.now());
        pc.setNotes(notes);
        PeriodClosing saved = closingRepository.save(pc);

        // Save expense category snapshot lines
        summary.expensesByCategory().forEach((cat, amt) -> {
            ClosingSnapshotLine line = new ClosingSnapshotLine();
            line.setPeriodClosing(saved);
            line.setLineType("EXPENSE_CATEGORY");
            line.setReferenceLabel(cat);
            line.setAmount(amt);
            line.setDetails("Operating expense category total");
            lineRepository.save(line);
        });

        // Mark work entries in range as periodClosed
        List<WorkEntry> works = workEntryRepository
                .findByBusinessIdAndWorkDateBetweenOrderByWorkDateDescIdDesc(business.getId(), startDate, endDate);
        for (WorkEntry w : works) {
            w.setPeriodClosed(true);
            workEntryRepository.save(w);
        }

        // Snapshot partner profit allocations (and optionally post to Settlement Ledger once)
        if (partnership != null) {
            List<PartnershipMember> members = memberRepository.findByPartnershipIdAndStatus(partnership.getId(), "ACTIVE");
            if (!members.isEmpty()) {
                Map<Long, BigDecimal> pctMap = new LinkedHashMap<>();
                members.forEach(m -> pctMap.put(m.getUser().getId(), m.getProfitSharePct()));
                Map<Long, BigDecimal> shares = MoneyUtils.splitByPercentages(summary.operatingProfit(), pctMap);
                for (PartnershipMember m : members) {
                    BigDecimal share = shares.getOrDefault(m.getUser().getId(), MoneyUtils.ZERO);
                    ClosingSnapshotLine pline = new ClosingSnapshotLine();
                    pline.setPeriodClosing(saved);
                    pline.setLineType("PARTNER_PROFIT_ALLOCATION");
                    pline.setReferenceLabel(m.getUser().getFullName() + " (" + m.getProfitSharePct().stripTrailingZeros().toPlainString() + "%)");
                    pline.setPartnerUser(m.getUser());
                    pline.setAmount(share);
                    pline.setDetails("Profit allocation (not cash distribution)");
                    lineRepository.save(pline);

                    if (postProfitAllocations && share.compareTo(BigDecimal.ZERO) != 0
                            && !settlementRepository.existsBySourceTypeAndSourceIdAndPartnerUserId(
                                    "PERIOD_CLOSING", saved.getId(), m.getUser().getId())) {
                        PartnerSettlementEntry entry = new PartnerSettlementEntry();
                        entry.setPartnership(partnership);
                        entry.setBusiness(business);
                        entry.setPartnerUser(m.getUser());
                        entry.setEntryDate(endDate);
                        entry.setEntryType(SettlementEntryType.PROFIT_ALLOCATION);
                        entry.setAmountSigned(share);
                        entry.setSourceType("PERIOD_CLOSING");
                        entry.setSourceId(saved.getId());
                        entry.setDescription("Profit allocation for " + saved.getPeriodLabel() + " (v" + partnership.getCurrentVersionNo() + ")");
                        entry.setAgreementVersionNo(partnership.getCurrentVersionNo());
                        entry.setCreatedBy(actor);
                        settlementRepository.save(entry);
                    }
                }
            }
        }

        auditService.record(business.getId(), actor, "PERIOD_CLOSED", "PeriodClosing", saved.getId(),
                "Closed reporting period " + saved.getPeriodLabel(),
                "income=" + saved.getTotalIncome() + ", expenses=" + saved.getTotalExpenses()
                        + ", profit=" + saved.getOperatingProfit() + ", netCash=" + saved.getNetCashFlow());
        return saved;
    }

    public List<PeriodClosing> listClosings(Long businessId) {
        return closingRepository.findByBusinessIdOrderByStartDateDescIdDesc(businessId);
    }

    public List<ClosingSnapshotLine> listLines(Long closingId) {
        return lineRepository.findByPeriodClosingIdOrderByIdAsc(closingId);
    }
}
