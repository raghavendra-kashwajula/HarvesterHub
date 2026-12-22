package com.harvesterhub.repository;

import com.harvesterhub.entity.WorkEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

public interface WorkEntryRepository extends JpaRepository<WorkEntry, Long> {
    @EntityGraph(attributePaths = {"machine", "farmer"})
    List<WorkEntry> findByBusinessIdOrderByWorkDateDescIdDesc(Long businessId);
    List<WorkEntry> findTop10ByBusinessIdOrderByWorkDateDescIdDesc(Long businessId);
    List<WorkEntry> findByBusinessIdAndWorkDateBetweenOrderByWorkDateDescIdDesc(Long businessId, LocalDate start, LocalDate end);
    List<WorkEntry> findByMachineIdOrderByWorkDateDescIdDesc(Long machineId);
    Optional<WorkEntry> findByIdAndBusinessId(Long id, Long businessId);
}
