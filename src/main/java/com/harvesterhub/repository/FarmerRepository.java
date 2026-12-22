package com.harvesterhub.repository;

import com.harvesterhub.entity.Farmer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FarmerRepository extends JpaRepository<Farmer, Long> {
    List<Farmer> findByBusinessIdOrderByNameAsc(Long businessId);
    List<Farmer> findByBusinessIdAndActiveTrueOrderByNameAsc(Long businessId);
    Optional<Farmer> findByIdAndBusinessId(Long id, Long businessId);
}
