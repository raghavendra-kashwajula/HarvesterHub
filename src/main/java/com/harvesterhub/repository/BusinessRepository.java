package com.harvesterhub.repository;

import com.harvesterhub.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BusinessRepository extends JpaRepository<Business, Long> {
    List<Business> findByOwnerIdOrderByCreatedAtAsc(Long ownerId);
    Optional<Business> findFirstByOwnerIdOrderByCreatedAtAsc(Long ownerId);
}
