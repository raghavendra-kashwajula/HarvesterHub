package com.harvesterhub.repository;

import com.harvesterhub.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, Long> {
    Optional<ExpenseCategory> findByCode(String code);
    List<ExpenseCategory> findAllByOrderByNameAsc();
}
