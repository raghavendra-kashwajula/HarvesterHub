package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.CustomerCharge;
import com.harvesterhub.entity.CustomerPayment;
import com.harvesterhub.entity.Farmer;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.WorkEntry;
import com.harvesterhub.entity.enums.ChargeStatus;
import com.harvesterhub.entity.enums.PaymentDirection;
import com.harvesterhub.entity.enums.PaymentStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.exception.ResourceNotFoundException;
import com.harvesterhub.financial.MoneyUtils;
import com.harvesterhub.repository.CustomerChargeRepository;
import com.harvesterhub.repository.CustomerPaymentRepository;
import com.harvesterhub.repository.FarmerRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class FarmerService {

    private final FarmerRepository farmerRepository;
    private final CustomerChargeRepository chargeRepository;
    private final CustomerPaymentRepository customerPaymentRepository;
    private final PaymentRepository paymentRepository;
    private final WorkEntryRepository workEntryRepository;
    private final AuditService auditService;

    public FarmerService(FarmerRepository farmerRepository,
                         CustomerChargeRepository chargeRepository,
                         CustomerPaymentRepository customerPaymentRepository,
                         PaymentRepository paymentRepository,
                         WorkEntryRepository workEntryRepository,
                         AuditService auditService) {
        this.farmerRepository = farmerRepository;
        this.chargeRepository = chargeRepository;
        this.customerPaymentRepository = customerPaymentRepository;
        this.paymentRepository = paymentRepository;
        this.workEntryRepository = workEntryRepository;
        this.auditService = auditService;
    }

    public List<Farmer> listFarmers(Long businessId) {
        return farmerRepository.findByBusinessIdOrderByNameAsc(businessId);
    }

    public Farmer getForBusiness(Long farmerId, Long businessId) {
        return farmerRepository.findByIdAndBusinessId(farmerId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found in this business."));
    }

    @Transactional
    public Farmer createFarmer(Business business, User actor, String name, String phone,
                               String village, String district, String notes) {
        Farmer f = new Farmer();
        f.setBusiness(business);
        f.setName(name.trim());
        f.setPhone(phone);
        f.setVillage(village);
        f.setDistrict(district);
        f.setNotes(notes);
        f.setActive(true);
        Farmer saved = farmerRepository.save(f);
        auditService.record(business.getId(), actor, "FARMER_CREATED", "Farmer", saved.getId(),
                "Registered farmer/customer", "name=" + saved.getName() + ", village=" + saved.getVillage());
        return saved;
    }

    @Transactional
    public CustomerCharge createManualCharge(Business business, User actor, Long farmerId,
                                             LocalDate chargeDate, String description,
                                             BigDecimal amount, LocalDate dueDate) {
        BigDecimal amt = MoneyUtils.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Charge amount must be greater than zero.");
        }
        Farmer farmer = getForBusiness(farmerId, business.getId());
        CustomerCharge charge = new CustomerCharge();
        charge.setBusiness(business);
        charge.setFarmer(farmer);
        charge.setChargeDate(chargeDate != null ? chargeDate : LocalDate.now());
        charge.setDescription(description.trim());
        charge.setAmount(amt);
        charge.setPaidAmount(MoneyUtils.ZERO);
        charge.setDueDate(dueDate);
        charge.setStatus(ChargeStatus.OPEN);
        charge.setCreatedBy(actor);
        CustomerCharge saved = chargeRepository.save(charge);

        auditService.record(business.getId(), actor, "CHARGE_CREATED", "CustomerCharge", saved.getId(),
                "Recorded customer charge", "farmer=" + farmer.getName() + ", amount=" + amt);
        return saved;
    }

    /**
     * Records a full or partial customer payment against an existing charge.
     * NEVER creates a second income charge — updates paidAmount and logs cash inflow.
     */
    @Transactional
    public CustomerPayment recordCustomerPayment(Business business, User actor, Long chargeId,
                                                 LocalDate paymentDate, BigDecimal amount,
                                                 String paymentMethod, String referenceNo, String notes) {
        BigDecimal amt = MoneyUtils.money(amount);
        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Payment amount must be greater than zero.");
        }
        CustomerCharge charge = chargeRepository.findByIdAndBusinessId(chargeId, business.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer charge not found."));
        if (charge.getStatus() == ChargeStatus.VOID) {
            throw new BusinessRuleException("Cannot record payment on a voided charge.");
        }
        BigDecimal remaining = charge.getOutstandingBalance();
        if (amt.compareTo(remaining) > 0) {
            throw new BusinessRuleException("Payment exceeds the remaining balance of ₹" + remaining.toPlainString() + ".");
        }

        CustomerPayment cp = new CustomerPayment();
        cp.setBusiness(business);
        cp.setFarmer(charge.getFarmer());
        cp.setCharge(charge);
        cp.setPaymentDate(paymentDate != null ? paymentDate : LocalDate.now());
        cp.setAmount(amt);
        cp.setPaymentMethod(paymentMethod != null && !paymentMethod.isBlank() ? paymentMethod : "CASH");
        cp.setReferenceNo(referenceNo);
        cp.setNotes(notes);
        cp.setRecordedBy(actor);
        CustomerPayment saved = customerPaymentRepository.save(cp);

        // Update charge paid total & status
        BigDecimal newPaid = MoneyUtils.safeAdd(charge.getPaidAmount(), amt);
        charge.setPaidAmount(newPaid);
        if (newPaid.compareTo(charge.getAmount()) >= 0) {
            charge.setStatus(ChargeStatus.PAID);
        } else {
            charge.setStatus(ChargeStatus.PARTIAL);
        }
        chargeRepository.save(charge);

        // Sync linked work entry payment status if present
        WorkEntry work = charge.getWorkEntry();
        if (work != null) {
            work.setPaymentStatus(charge.getStatus() == ChargeStatus.PAID
                    ? PaymentStatus.PAID : PaymentStatus.PARTIAL);
            workEntryRepository.save(work);
        }

        // Record cash inflow in Business Cash Ledger (NOT a new income charge!)
        Payment cashIn = new Payment();
        cashIn.setBusiness(business);
        cashIn.setDirection(PaymentDirection.IN);
        cashIn.setPaymentType("CUSTOMER_PAYMENT");
        cashIn.setPaymentDate(cp.getPaymentDate());
        cashIn.setAmount(amt);
        cashIn.setPaymentMethod(cp.getPaymentMethod());
        cashIn.setPayerOrPayee(charge.getFarmer().getName());
        cashIn.setReferenceNo(referenceNo);
        cashIn.setNotes("Against charge #" + charge.getId() + (notes != null && !notes.isBlank() ? " — " + notes : ""));
        cashIn.setRecordedBy(actor);
        paymentRepository.save(cashIn);

        auditService.record(business.getId(), actor, "CUSTOMER_PAYMENT_RECORDED", "CustomerPayment", saved.getId(),
                "Collected payment against charge #" + charge.getId(),
                "amount=" + amt + ", newOutstanding=" + charge.getOutstandingBalance());
        return saved;
    }

    public List<CustomerCharge> listCharges(Long businessId) {
        return chargeRepository.findByBusinessIdOrderByChargeDateDescIdDesc(businessId);
    }

    public List<CustomerPayment> listPayments(Long businessId) {
        return customerPaymentRepository.findByBusinessIdOrderByPaymentDateDescIdDesc(businessId);
    }

    public BigDecimal totalOutstandingReceivables(Long businessId) {
        return chargeRepository.findByBusinessIdAndStatusIn(businessId, List.of(ChargeStatus.OPEN, ChargeStatus.PARTIAL))
                .stream()
                .map(CustomerCharge::getOutstandingBalance)
                .reduce(MoneyUtils.ZERO, MoneyUtils::safeAdd);
    }
}
