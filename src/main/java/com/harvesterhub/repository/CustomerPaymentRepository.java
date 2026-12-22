package com.harvesterhub.repository;

import com.harvesterhub.entity.CustomerPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

public interface CustomerPaymentRepository extends JpaRepository<CustomerPayment, Long> {
    @EntityGraph(attributePaths = {"farmer", "charge"})
    List<CustomerPayment> findByBusinessIdOrderByPaymentDateDescIdDesc(Long businessId);
    List<CustomerPayment> findByBusinessIdAndPaymentDateBetweenOrderByPaymentDateDesc(Long businessId, LocalDate start, LocalDate end);
    List<CustomerPayment> findByChargeIdOrderByPaymentDateDesc(Long chargeId);
    List<CustomerPayment> findByFarmerIdOrderByPaymentDateDesc(Long farmerId);
}
