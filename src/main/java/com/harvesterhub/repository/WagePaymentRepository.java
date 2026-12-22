package com.harvesterhub.repository;

import com.harvesterhub.entity.WagePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface WagePaymentRepository extends JpaRepository<WagePayment, Long> {
    List<WagePayment> findByBusinessIdOrderByPaymentDateDescIdDesc(Long businessId);
    List<WagePayment> findByEmployeeIdOrderByPaymentDateDescIdDesc(Long employeeId);
    List<WagePayment> findByWageEntryIdOrderByPaymentDateDesc(Long wageEntryId);
}
