package com.harvesterhub.repository;

import com.harvesterhub.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByBusinessIdOrderByPaymentDateDescIdDesc(Long businessId);
    List<Payment> findTop10ByBusinessIdOrderByPaymentDateDescIdDesc(Long businessId);
    List<Payment> findByBusinessIdAndPaymentDateBetweenOrderByPaymentDateDescIdDesc(Long businessId, LocalDate start, LocalDate end);
    List<Payment> findByPartnershipIdOrderByPaymentDateDescIdDesc(Long partnershipId);
}
