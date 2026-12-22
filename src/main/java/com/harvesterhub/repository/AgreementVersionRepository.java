package com.harvesterhub.repository;

import com.harvesterhub.entity.AgreementVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AgreementVersionRepository extends JpaRepository<AgreementVersion, Long> {
    List<AgreementVersion> findByPartnershipIdOrderByVersionNoDesc(Long partnershipId);
    Optional<AgreementVersion> findByPartnershipIdAndVersionNo(Long partnershipId, int versionNo);
}
