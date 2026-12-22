package com.harvesterhub.repository;

import com.harvesterhub.entity.PartnershipMember;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PartnershipMemberRepository extends JpaRepository<PartnershipMember, Long> {
    List<PartnershipMember> findByPartnershipIdOrderByIdAsc(Long partnershipId);
    List<PartnershipMember> findByPartnershipIdAndStatus(Long partnershipId, String status);
    List<PartnershipMember> findByUserIdAndStatus(Long userId, String status);
    Optional<PartnershipMember> findByPartnershipIdAndUserId(Long partnershipId, Long userId);
    boolean existsByPartnershipIdAndUserIdAndStatus(Long partnershipId, Long userId, String status);
}
