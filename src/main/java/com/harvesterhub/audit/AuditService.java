package com.harvesterhub.audit;

import com.harvesterhub.entity.AuditEvent;
import com.harvesterhub.entity.User;
import com.harvesterhub.repository.AuditEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional
    public void record(Long businessId, User actor, String action, String entityType,
                       Object entityId, String reason, String previousValues,
                       String newValues, Long relatedRequestId) {
        AuditEvent event = new AuditEvent();
        event.setBusinessId(businessId);
        event.setActorUserId(actor != null ? actor.getId() : null);
        event.setActorEmail(actor != null ? actor.getEmail() : "system");
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId != null ? String.valueOf(entityId) : null);
        event.setReason(reason);
        event.setPreviousValues(previousValues);
        event.setNewValues(newValues);
        event.setRelatedRequestId(relatedRequestId);
        auditEventRepository.save(event);
    }

    @Transactional
    public void record(Long businessId, User actor, String action, String entityType,
                       Object entityId, String reason, String newValues) {
        record(businessId, actor, action, entityType,
                entityId != null ? String.valueOf(entityId) : null,
                reason, null, newValues, null);
    }

    public List<AuditEvent> listForBusiness(Long businessId) {
        return auditEventRepository.findTop100ByBusinessIdOrderByCreatedAtDesc(businessId);
    }

    public List<AuditEvent> listAllRecent() {
        return auditEventRepository.findTop100ByOrderByCreatedAtDesc();
    }
}
