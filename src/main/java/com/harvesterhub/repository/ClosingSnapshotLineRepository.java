package com.harvesterhub.repository;

import com.harvesterhub.entity.ClosingSnapshotLine;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClosingSnapshotLineRepository extends JpaRepository<ClosingSnapshotLine, Long> {
    List<ClosingSnapshotLine> findByPeriodClosingIdOrderByIdAsc(Long periodClosingId);
}
