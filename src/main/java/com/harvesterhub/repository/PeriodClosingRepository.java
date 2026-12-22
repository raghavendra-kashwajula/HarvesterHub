package com.harvesterhub.repository;

import com.harvesterhub.entity.PeriodClosing;
import com.harvesterhub.entity.enums.ClosingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PeriodClosingRepository extends JpaRepository<PeriodClosing, Long> {
    List<PeriodClosing> findByBusinessIdOrderByStartDateDescIdDesc(Long businessId);
    Optional<PeriodClosing> findByIdAndBusinessId(Long id, Long businessId);
    boolean existsByBusinessIdAndStatusAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        Long businessId, ClosingStatus status, LocalDate date1, LocalDate date2);
}
