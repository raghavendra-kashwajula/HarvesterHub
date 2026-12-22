package com.harvesterhub.repository;

import com.harvesterhub.entity.JobListing;
import com.harvesterhub.entity.enums.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface JobListingRepository extends JpaRepository<JobListing, Long> {
    List<JobListing> findByStatusOrderByCreatedAtDesc(JobStatus status);
    List<JobListing> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
    Optional<JobListing> findByIdAndBusinessId(Long id, Long businessId);
}
