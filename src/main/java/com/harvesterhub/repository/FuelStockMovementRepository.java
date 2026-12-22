package com.harvesterhub.repository;

import com.harvesterhub.entity.FuelStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FuelStockMovementRepository extends JpaRepository<FuelStockMovement, Long> {
    List<FuelStockMovement> findByBusinessIdOrderByMovementDateDescIdDesc(Long businessId);
    Optional<FuelStockMovement> findTopByBusinessIdOrderByIdDesc(Long businessId);
}
