package com.harvesterhub.repository;

import com.harvesterhub.entity.CustomerCharge;
import com.harvesterhub.entity.enums.ChargeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface CustomerChargeRepository extends JpaRepository<CustomerCharge, Long> {
    @EntityGraph(attributePaths = {"farmer"})
    List<CustomerCharge> findByBusinessIdOrderByChargeDateDescIdDesc(Long businessId);
    List<CustomerCharge> findByBusinessIdAndChargeDateBetweenOrderByChargeDateDesc(Long businessId, LocalDate start, LocalDate end);
    List<CustomerCharge> findByFarmerIdOrderByChargeDateDesc(Long farmerId);
    List<CustomerCharge> findByBusinessIdAndStatusIn(Long businessId, List<ChargeStatus> statuses);
    Optional<CustomerCharge> findByWorkEntryId(Long workEntryId);
    Optional<CustomerCharge> findByIdAndBusinessId(Long id, Long businessId);
}
