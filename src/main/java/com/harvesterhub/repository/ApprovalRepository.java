package com.harvesterhub.repository;

import com.harvesterhub.entity.Approval;
import com.harvesterhub.entity.enums.ApprovalDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
    List<Approval> findByChangeRequestIdOrderByIdAsc(Long changeRequestId);
    Optional<Approval> findByChangeRequestIdAndApproverUserId(Long changeRequestId, Long approverUserId);
    List<Approval> findByApproverUserIdAndDecisionOrderByCreatedAtDesc(Long approverUserId, ApprovalDecision decision);
    long countByApproverUserIdAndDecision(Long approverUserId, ApprovalDecision decision);
}
