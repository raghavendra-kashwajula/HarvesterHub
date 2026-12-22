package com.harvesterhub.repository;

import com.harvesterhub.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    List<Expense> findByBusinessIdOrderByExpenseDateDescIdDesc(Long businessId);
    List<Expense> findTop10ByBusinessIdOrderByExpenseDateDescIdDesc(Long businessId);
    List<Expense> findByBusinessIdAndExpenseDateBetweenOrderByExpenseDateDescIdDesc(Long businessId, LocalDate start, LocalDate end);
    List<Expense> findByMachineIdOrderByExpenseDateDescIdDesc(Long machineId);
    Optional<Expense> findByIdAndBusinessId(Long id, Long businessId);
    Optional<Expense> findBySourceFuelConsumptionId(Long fuelConsumptionId);
    Optional<Expense> findBySourceWageEntryId(Long wageEntryId);
}
