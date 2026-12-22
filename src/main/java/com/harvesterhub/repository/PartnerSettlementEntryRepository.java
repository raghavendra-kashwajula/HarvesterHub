package com.harvesterhub.repository;

import com.harvesterhub.entity.PartnerSettlementEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface PartnerSettlementEntryRepository extends JpaRepository<PartnerSettlementEntry, Long> {
    List<PartnerSettlementEntry> findByPartnershipIdOrderByEntryDateDescIdDesc(Long partnershipId);
    List<PartnerSettlementEntry> findByPartnershipIdAndPartnerUserIdOrderByEntryDateAscIdAsc(Long partnershipId, Long partnerUserId);
    List<PartnerSettlementEntry> findByPartnershipIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(Long partnershipId, LocalDate start, LocalDate end);
    boolean existsBySourceTypeAndSourceIdAndPartnerUserId(String sourceType, Long sourceId, Long partnerUserId);
}
