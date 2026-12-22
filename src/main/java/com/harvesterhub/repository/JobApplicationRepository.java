package com.harvesterhub.repository;

import com.harvesterhub.entity.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    List<JobApplication> findByJobListingIdOrderByCreatedAtDesc(Long jobListingId);
    List<JobApplication> findByApplicantUserIdOrderByCreatedAtDesc(Long applicantUserId);
    boolean existsByJobListingIdAndApplicantUserId(Long jobListingId, Long applicantUserId);
    Optional<JobApplication> findByIdAndApplicantUserId(Long id, Long applicantUserId);
}
