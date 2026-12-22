package com.harvesterhub.repository;

import com.harvesterhub.entity.FuelPurchase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FuelPurchaseRepository extends JpaRepository<FuelPurchase, Long> {
    List<FuelPurchase> findByBusinessIdOrderByPurchaseDateDescIdDesc(Long businessId);
    List<FuelPurchase> findByBusinessIdAndPurchaseDateBetweenOrderByPurchaseDateDesc(Long businessId, LocalDate start, LocalDate end);
}
