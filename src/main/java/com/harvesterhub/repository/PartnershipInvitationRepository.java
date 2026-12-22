package com.harvesterhub.repository;

import com.harvesterhub.entity.PartnershipInvitation;
import com.harvesterhub.entity.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PartnershipInvitationRepository extends JpaRepository<PartnershipInvitation, Long> {
    Optional<PartnershipInvitation> findByTokenHash(String tokenHash);
    List<PartnershipInvitation> findByPartnershipIdOrderByCreatedAtDesc(Long partnershipId);
    List<PartnershipInvitation> findByIntendedEmailIgnoreCaseAndStatusOrderByCreatedAtDesc(String email, InvitationStatus status);
    List<PartnershipInvitation> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
}
