package com.harvesterhub.repository;

import com.harvesterhub.entity.FuelConsumption;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface FuelConsumptionRepository extends JpaRepository<FuelConsumption, Long> {
    List<FuelConsumption> findByBusinessIdOrderByConsumptionDateDescIdDesc(Long businessId);
    List<FuelConsumption> findByBusinessIdAndConsumptionDateBetweenOrderByConsumptionDateDesc(Long businessId, LocalDate start, LocalDate end);
    List<FuelConsumption> findByMachineIdOrderByConsumptionDateDesc(Long machineId);
}
