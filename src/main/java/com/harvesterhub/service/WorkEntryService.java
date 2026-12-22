package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.CustomerCharge;
import com.harvesterhub.entity.Employee;
import com.harvesterhub.entity.Farmer;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.ChargeStatus;
import com.harvesterhub.entity.enums.ClosingStatus;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.entity.enums.WorkStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.CustomerChargeRepository;
import com.harvesterhub.repository.EmployeeRepository;
import com.harvesterhub.repository.FarmerRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PeriodClosingRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class WorkEntryService {

    private final WorkEntryRepository workEntryRepository;
    private final MachineRepository machineRepository;
    private final FarmerRepository farmerRepository;
    private final EmployeeRepository employeeRepository;
    private final CustomerChargeRepository chargeRepository;
    private final PeriodClosingRepository closingRepository;
    private final AuditService auditService;

    public WorkEntryService(WorkEntryRepository workEntryRepository,
                            MachineRepository machineRepository,
                            FarmerRepository farmerRepository,
                            EmployeeRepository employeeRepository,
                            CustomerChargeRepository chargeRepository,
                            PeriodClosingRepository closingRepository,
                            AuditService auditService) {
        this.workEntryRepository = workEntryRepository;
        this.machineRepository = machineRepository;
        this.farmerRepository = farmerRepository;
        this.employeeRepository = employeeRepository;
        this.chargeRepository = chargeRepository;
        this.closingRepository = closingRepository;
        this.auditService = auditService;
    }

    public List<WorkEntry> listForBusiness(Long businessId) {
        return workEntryRepository.findByBusinessIdOrderByWorkDateDescIdDesc(businessId);
    }

    public WorkEntry getForBusiness(Long workId, Long businessId) {
        return workEntryRepository.findByIdAndBusinessId(workId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Work entry not found."));
    }

    @Transactional
    public WorkEntry createWorkEntry(Business business, User actor, LocalDate workDate, Long machineId,
                                     Long farmerId, String village, String cropOrWorkType,
                                     BigDecimal landArea, String areaUnit, BigDecimal agreedRate,
                                     Long driverEmployeeId, Long helperEmployeeId, BigDecimal operatingHours,
                                     WorkStatus workStatus, String notes) {
        LocalDate date = workDate != null ? workDate : LocalDate.now();
        if (closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, date, date)) {
            throw new BusinessRuleException("Cannot record work inside a closed reporting period.");
        }
        if (landArea == null || landArea.compareTo(BigDecimal.ZERO) <= 0
                || agreedRate == null || agreedRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Land area and agreed rate must be greater than zero.");
        }

        Machine machine = machineRepository.findByIdAndBusinessId(machineId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found."));
        Farmer farmer = farmerRepository.findByIdAndBusinessId(farmerId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found."));
        Employee driver = driverEmployeeId != null
                ? employeeRepository.findByIdAndBusinessId(driverEmployeeId, business.getId()).orElse(null)
                : null;
        Employee helper = helperEmployeeId != null
                ? employeeRepository.findByIdAndBusinessId(helperEmployeeId, business.getId()).orElse(null)
                : null;

        BigDecimal chargeAmount = MoneyUtils.multiply(landArea, agreedRate);
        WorkEntry entry = new WorkEntry();
        entry.setBusiness(business);
        entry.setMachine(machine);
        entry.setFarmer(farmer);
        entry.setWorkDate(date);
        entry.setVillage(village != null && !village.isBlank() ? village.trim() : farmer.getVillage());
        entry.setCropOrWorkType(cropOrWorkType.trim());
        entry.setLandArea(landArea);
        entry.setAreaUnit(areaUnit != null && !areaUnit.isBlank() ? areaUnit : "ACRE");
        entry.setAgreedRate(MoneyUtils.money(agreedRate));
        entry.setCalculatedCharge(chargeAmount);
        entry.setDriverEmployee(driver);
        entry.setHelperEmployee(helper);
        entry.setOperatingHours(operatingHours);
        entry.setWorkStatus(workStatus != null ? workStatus : WorkStatus.COMPLETED);
        // Never treat work completion as proof of payment!
        entry.setPaymentStatus(PaymentStatus.UNPAID);
        entry.setNotes(notes);
        entry.setCreatedBy(actor);
        WorkEntry saved = workEntryRepository.save(entry);

        // Generate single linked receivable charge if completed or in progress
        if (saved.getWorkStatus() == WorkStatus.COMPLETED) {
            CustomerCharge charge = new CustomerCharge();
            charge.setBusiness(business);
            charge.setFarmer(farmer);
            charge.setWorkEntry(saved);
            charge.setChargeDate(date);
            charge.setDescription(saved.getCropOrWorkType() + " — " + saved.getLandArea() + " " + saved.getAreaUnit() + " (" + machine.getMachineName() + ")");
            charge.setAmount(chargeAmount);
            charge.setPaidAmount(MoneyUtils.ZERO);
            charge.setDueDate(date.plusDays(15));
            charge.setStatus(ChargeStatus.OPEN);
            charge.setCreatedBy(actor);
            chargeRepository.save(charge);
        }

        auditService.record(business.getId(), actor, "WORK_CREATED", "WorkEntry", saved.getId(),
                "Recorded agricultural work entry",
                "machine=" + machine.getMachineName() + ", farmer=" + farmer.getName() + ", charge=" + chargeAmount);
        return saved;
    }

    /**
     * Updates a work entry and synchronizes its single linked CustomerCharge without duplicating income.
     */
    @Transactional
    public WorkEntry updateWorkEntry(Long workId, Business business, User actor,
                                     String cropOrWorkType, BigDecimal landArea, BigDecimal agreedRate,
                                     WorkStatus workStatus, String notes, String editReason) {
        WorkEntry entry = getForBusiness(workId, business.getId());
        if (entry.isPeriodClosed() || closingRepository.existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                business.getId(), ClosingStatus.CLOSED, entry.getWorkDate(), entry.getWorkDate())) {
            throw new BusinessRuleException("Closed-period work entries cannot be edited directly. Use a change request or adjustment.");
        }
        String prev = "charge=" + entry.getCalculatedCharge() + ", status=" + entry.getWorkStatus();
        BigDecimal newCharge = MoneyUtils.multiply(landArea, agreedRate);
        entry.setCropOrWorkType(cropOrWorkType.trim());
        entry.setLandArea(landArea);
        entry.setAgreedRate(MoneyUtils.money(agreedRate));
        entry.setCalculatedCharge(newCharge);
        entry.setWorkStatus(workStatus != null ? workStatus : entry.getWorkStatus());
        entry.setNotes(notes);
        WorkEntry saved = workEntryRepository.save(entry);

        // Update existing linked charge rather than inserting a duplicate!
        chargeRepository.findByWorkEntryId(saved.getId()).ifPresentOrElse(existing -> {
            if (newCharge.compareTo(existing.getPaidAmount()) < 0) {
                throw new BusinessRuleException("Updated charge cannot be less than already collected amount of ₹" + existing.getPaidAmount().toPlainString() + ".");
            }
            existing.setAmount(newCharge);
            existing.setDescription(saved.getCropOrWorkType() + " — " + saved.getLandArea() + " " + saved.getAreaUnit() + " (" + saved.getMachine().getMachineName() + ")");
            if (saved.getWorkStatus() == WorkStatus.CANCELLED && existing.getPaidAmount().compareTo(BigDecimal.ZERO) == 0) {
                existing.setStatus(ChargeStatus.VOID);
            } else if (existing.getPaidAmount().compareTo(newCharge) >= 0 && newCharge.compareTo(BigDecimal.ZERO) > 0) {
                existing.setStatus(ChargeStatus.PAID);
                saved.setPaymentStatus(PaymentStatus.PAID);
            } else if (existing.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                existing.setStatus(ChargeStatus.PARTIAL);
                saved.setPaymentStatus(PaymentStatus.PARTIAL);
            } else {
                existing.setStatus(ChargeStatus.OPEN);
                saved.setPaymentStatus(PaymentStatus.UNPAID);
            }
            chargeRepository.save(existing);
            workEntryRepository.save(saved);
        }, () -> {
            if (saved.getWorkStatus() == WorkStatus.COMPLETED) {
                CustomerCharge charge = new CustomerCharge();
                charge.setBusiness(business);
                charge.setFarmer(saved.getFarmer());
                charge.setWorkEntry(saved);
                charge.setChargeDate(saved.getWorkDate());
                charge.setDescription(saved.getCropOrWorkType() + " — " + saved.getLandArea() + " " + saved.getAreaUnit() + " (" + saved.getMachine().getMachineName() + ")");
                charge.setAmount(newCharge);
                charge.setPaidAmount(MoneyUtils.ZERO);
                charge.setDueDate(saved.getWorkDate().plusDays(15));
                charge.setStatus(ChargeStatus.OPEN);
                charge.setCreatedBy(actor);
                chargeRepository.save(charge);
            }
        });

        auditService.record(business.getId(), actor, "WORK_UPDATED", "WorkEntry", saved.getId(),
                editReason != null && !editReason.isBlank() ? editReason : "Updated work entry",
                prev, "charge=" + newCharge + ", status=" + saved.getWorkStatus(), null);
        return saved;
    }
}
