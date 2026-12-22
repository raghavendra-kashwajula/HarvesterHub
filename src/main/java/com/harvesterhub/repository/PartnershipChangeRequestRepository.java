package com.harvesterhub.repository;

import com.harvesterhub.entity.PartnershipChangeRequest;
import com.harvesterhub.entity.enums.ChangeRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PartnershipChangeRequestRepository extends JpaRepository<PartnershipChangeRequest, Long> {
    List<PartnershipChangeRequest> findByPartnershipIdOrderByCreatedAtDesc(Long partnershipId);
    List<PartnershipChangeRequest> findByPartnershipIdInAndStatusOrderByCreatedAtDesc(List<Long> partnershipIds, ChangeRequestStatus status);
    List<PartnershipChangeRequest> findByPartnershipIdInOrderByCreatedAtDesc(List<Long> partnershipIds);
    long countByPartnershipIdInAndStatus(List<Long> partnershipIds, ChangeRequestStatus status);
}
