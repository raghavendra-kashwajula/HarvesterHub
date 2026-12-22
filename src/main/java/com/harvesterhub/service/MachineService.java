package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.Machine;
import com.harvesterhub.entity.MachineAssignment;
import com.harvesterhub.entity.Partnership;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.MachineStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.MachineAssignmentRepository;
import com.harvesterhub.repository.MachineRepository;
import com.harvesterhub.repository.PartnershipRepository;
import com.harvesterhub.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class MachineService {

    private final MachineRepository machineRepository;
    private final MachineAssignmentRepository assignmentRepository;
    private final UserRepository userRepository;
    private final PartnershipRepository partnershipRepository;
    private final AuditService auditService;

    public MachineService(MachineRepository machineRepository,
                          MachineAssignmentRepository assignmentRepository,
                          UserRepository userRepository,
                          PartnershipRepository partnershipRepository,
                          AuditService auditService) {
        this.machineRepository = machineRepository;
        this.assignmentRepository = assignmentRepository;
        this.userRepository = userRepository;
        this.partnershipRepository = partnershipRepository;
        this.auditService = auditService;
    }

    public List<Machine> listMachines(Long businessId, String query, MachineStatus status) {
        List<Machine> all = machineRepository.findByBusinessIdOrderByMachineNameAsc(businessId);
        return all.stream()
                .filter(m -> status == null || m.getCurrentStatus() == status)
                .filter(m -> {
                    if (query == null || query.isBlank()) return true;
                    String q = query.trim().toLowerCase();
                    return m.getMachineName().toLowerCase().contains(q)
                            || m.getRegistrationNumber().toLowerCase().contains(q)
                            || (m.getMake() != null && m.getMake().toLowerCase().contains(q))
                            || (m.getModel() != null && m.getModel().toLowerCase().contains(q));
                })
                .toList();
    }

    public Machine getForBusiness(Long machineId, Long businessId) {
        return machineRepository.findByIdAndBusinessId(machineId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Machine not found in this business."));
    }

    @Transactional
    public Machine createMachine(Business business, User actor, String name, String regNumber,
                                 String make, String model, LocalDate purchaseDate,
                                 BigDecimal purchasePrice, MachineStatus status,
                                 Long assignedDriverId, Long partnershipId, String notes) {
        String cleanReg = regNumber.trim().toUpperCase();
        if (machineRepository.existsByBusinessIdAndRegistrationNumberIgnoreCase(business.getId(), cleanReg)) {
            throw new BusinessRuleException("A machine with registration number " + cleanReg + " already exists.");
        }
        Machine m = new Machine();
        m.setBusiness(business);
        m.setMachineName(name.trim());
        m.setRegistrationNumber(cleanReg);
        m.setMake(make);
        m.setModel(model);
        m.setPurchaseDate(purchaseDate);
        m.setPurchasePrice(purchasePrice != null ? MoneyUtils.money(purchasePrice) : null);
        m.setCurrentStatus(status != null ? status : MachineStatus.AVAILABLE);
        m.setNotes(notes);
        m.setActive(m.getCurrentStatus() != MachineStatus.RETIRED);

        if (assignedDriverId != null) {
            User driver = userRepository.findById(assignedDriverId)
                    .orElseThrow(() -> new ResourceNotFoundException("Assigned driver account not found."));
            m.setAssignedDriver(driver);
        }
        if (partnershipId != null) {
            Partnership p = partnershipRepository.findByIdAndBusinessId(partnershipId, business.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Partnership not found in this business."));
            m.setPartnership(p);
        }
        Machine saved = machineRepository.save(m);

        if (saved.getAssignedDriver() != null) {
            MachineAssignment ma = new MachineAssignment();
            ma.setMachine(saved);
            ma.setDriver(saved.getAssignedDriver());
            ma.setAssignedFrom(LocalDate.now());
            ma.setActive(true);
            assignmentRepository.save(ma);
        }

        auditService.record(business.getId(), actor, "MACHINE_CREATED", "Machine", saved.getId(),
                "Registered harvester", "name=" + saved.getMachineName() + ", reg=" + saved.getRegistrationNumber());
        return saved;
    }

    @Transactional
    public Machine updateMachine(Long machineId, Business business, User actor, String name, String regNumber,
                                 String make, String model, LocalDate purchaseDate,
                                 BigDecimal purchasePrice, MachineStatus status,
                                 Long assignedDriverId, Long partnershipId, String notes) {
        Machine m = getForBusiness(machineId, business.getId());
        String cleanReg = regNumber.trim().toUpperCase();
        if (machineRepository.existsByBusinessIdAndRegistrationNumberIgnoreCaseAndIdNot(business.getId(), cleanReg, machineId)) {
            throw new BusinessRuleException("Another machine already uses registration number " + cleanReg + ".");
        }
        String prev = "name=" + m.getMachineName() + ", status=" + m.getCurrentStatus();
        User previousDriver = m.getAssignedDriver();

        m.setMachineName(name.trim());
        m.setRegistrationNumber(cleanReg);
        m.setMake(make);
        m.setModel(model);
        m.setPurchaseDate(purchaseDate);
        m.setPurchasePrice(purchasePrice != null ? MoneyUtils.money(purchasePrice) : null);
        m.setCurrentStatus(status != null ? status : m.getCurrentStatus());
        m.setActive(m.getCurrentStatus() != MachineStatus.RETIRED);
        m.setNotes(notes);

        User newDriver = null;
        if (assignedDriverId != null) {
            newDriver = userRepository.findById(assignedDriverId)
                    .orElseThrow(() -> new ResourceNotFoundException("Assigned driver account not found."));
        }
        m.setAssignedDriver(newDriver);

        if (partnershipId != null) {
            Partnership p = partnershipRepository.findByIdAndBusinessId(partnershipId, business.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Partnership not found in this business."));
            m.setPartnership(p);
        } else {
            m.setPartnership(null);
        }

        Machine saved = machineRepository.save(m);

        // Track assignment history when driver changes
        Long prevId = previousDriver != null ? previousDriver.getId() : null;
        Long newId = newDriver != null ? newDriver.getId() : null;
        if ((prevId == null && newId != null) || (prevId != null && !prevId.equals(newId))) {
            assignmentRepository.findByMachineIdAndActiveTrue(saved.getId()).forEach(ma -> {
                ma.setActive(false);
                ma.setAssignedTo(LocalDate.now());
                assignmentRepository.save(ma);
            });
            if (newDriver != null) {
                MachineAssignment ma = new MachineAssignment();
                ma.setMachine(saved);
                ma.setDriver(newDriver);
                ma.setAssignedFrom(LocalDate.now());
                ma.setActive(true);
                assignmentRepository.save(ma);
            }
        }

        auditService.record(business.getId(), actor, "MACHINE_UPDATED", "Machine", saved.getId(),
                "Updated machine details", prev,
                "name=" + saved.getMachineName() + ", status=" + saved.getCurrentStatus(), null);
        return saved;
    }

    public List<MachineAssignment> getAssignments(Long machineId) {
        return assignmentRepository.findByMachineIdOrderByAssignedFromDesc(machineId);
    }
}
