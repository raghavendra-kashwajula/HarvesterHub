package com.harvesterhub.repository;

import com.harvesterhub.entity.Partnership;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PartnershipRepository extends JpaRepository<Partnership, Long> {
    List<Partnership> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
    Optional<Partnership> findByIdAndBusinessId(Long id, Long businessId);
}
