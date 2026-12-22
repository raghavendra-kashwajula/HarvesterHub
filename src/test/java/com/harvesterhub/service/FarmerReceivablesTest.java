package com.harvesterhub.service;

import com.harvesterhub.audit.AuditService;
import com.harvesterhub.entity.Business;
import com.harvesterhub.entity.CustomerCharge;
import com.harvesterhub.entity.CustomerPayment;
import com.harvesterhub.entity.Farmer;
import com.harvesterhub.entity.Payment;
import com.harvesterhub.entity.User;
import com.harvesterhub.entity.enums.ChargeStatus;
import com.harvesterhub.exception.BusinessRuleException;
import com.harvesterhub.repository.CustomerChargeRepository;
import com.harvesterhub.repository.CustomerPaymentRepository;
import com.harvesterhub.repository.FarmerRepository;
import com.harvesterhub.repository.PaymentRepository;
import com.harvesterhub.repository.WorkEntryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FarmerReceivablesTest {

    @Mock private FarmerRepository farmerRepository;
    @Mock private CustomerChargeRepository chargeRepository;
    @Mock private CustomerPaymentRepository customerPaymentRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private WorkEntryRepository workEntryRepository;
    @Mock private AuditService auditService;

    @InjectMocks private FarmerService farmerService;

    @Test
    void partialPaymentReducesBalanceWithoutCreatingDuplicateCharge() {
        Business biz = new Business();
        ReflectionTestUtils.setField(biz, "id", 1L);
        User owner = new User();
        Farmer farmer = new Farmer();
        farmer.setName("Suresh Reddy");

        CustomerCharge charge = new CustomerCharge();
        ReflectionTestUtils.setField(charge, "id", 50L);
        charge.setFarmer(farmer);
        charge.setAmount(new BigDecimal("15000.00"));
        charge.setPaidAmount(new BigDecimal("0.00"));
        charge.setStatus(ChargeStatus.OPEN);

        when(chargeRepository.findByIdAndBusinessId(50L, 1L)).thenReturn(Optional.of(charge));
        when(customerPaymentRepository.save(any(CustomerPayment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        farmerService.recordCustomerPayment(biz, owner, 50L, LocalDate.now(),
                new BigDecimal("6000.00"), "UPI", "UTR123", "Part payment");

        assertEquals(new BigDecimal("15000.00"), charge.getAmount());
        assertEquals(new BigDecimal("6000.00"), charge.getPaidAmount());
        assertEquals(new BigDecimal("9000.00"), charge.getOutstandingBalance());
        assertEquals(ChargeStatus.PARTIAL, charge.getStatus());
        verify(chargeRepository, times(1)).save(charge);
        verify(paymentRepository, times(1)).save(any(Payment.class));
    }

    @Test
    void rejectsOverpaymentBeyondOutstandingBalance() {
        Business biz = new Business();
        ReflectionTestUtils.setField(biz, "id", 1L);
        CustomerCharge charge = new CustomerCharge();
        charge.setAmount(new BigDecimal("5000.00"));
        charge.setPaidAmount(new BigDecimal("3000.00"));
        charge.setStatus(ChargeStatus.PARTIAL);

        when(chargeRepository.findByIdAndBusinessId(51L, 1L)).thenReturn(Optional.of(charge));

        assertThrows(BusinessRuleException.class, () ->
                farmerService.recordCustomerPayment(biz, new User(), 51L, LocalDate.now(),
                        new BigDecimal("2500.00"), "CASH", null, null));
    }
}
