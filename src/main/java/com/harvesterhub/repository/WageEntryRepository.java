package com.harvesterhub.repository;

import com.harvesterhub.entity.WageEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WageEntryRepository extends JpaRepository<WageEntry, Long> {
    List<WageEntry> findByBusinessIdOrderByWorkDateDescIdDesc(Long businessId);
    List<WageEntry> findByBusinessIdAndWorkDateBetweenOrderByWorkDateDesc(Long businessId, LocalDate start, LocalDate end);
    List<WageEntry> findByEmployeeIdOrderByWorkDateDescIdDesc(Long employeeId);
    List<WageEntry> findByEmployeeIdInOrderByWorkDateDescIdDesc(List<Long> employeeIds);
    Optional<WageEntry> findByIdAndBusinessId(Long id, Long businessId);
}
