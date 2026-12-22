package com.harvesterhub.repository;

import com.harvesterhub.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findTop100ByBusinessIdOrderByCreatedAtDesc(Long businessId);
    List<AuditEvent> findTop100ByOrderByCreatedAtDesc();
}
